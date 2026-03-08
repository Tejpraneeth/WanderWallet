package com.wanderwallet.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanderwallet.model.TransitOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-powered transit advisor service.
 * Asks the LLM for factual transport options between two locations
 * and parses the response into a typed list of TransitOption objects.
 *
 * Data Flow:
 *   TransitController -> AiTransitAdvisorService -> AI API -> List<TransitOption>
 */
@Service
public class AiTransitAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(AiTransitAdvisorService.class);
    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 10000; // 10 seconds between retries

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final WebClient webClient;

    @Value("${ai.api.key}")
    private String apiKey;

    @Value("${ai.api.url}")
    private String apiUrl;

    @Value("${ai.provider}")
    private String aiProvider;

    public AiTransitAdvisorService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Gets transit options between two locations using AI.
     */
    public List<TransitOption> getTransitOptions(String origin, String destination) {
        String prompt = String.format(
            "You are a transit and transportation expert. Provide realistic transit options " +
            "from \"%s\" to \"%s\". " +
            "You MUST respond with ONLY a valid JSON array — no markdown, no explanation, no extra text. " +
            "The JSON MUST be an array matching this EXACT structure:\n" +
            "[\n" +
            "  {\n" +
            "    \"mode\": \"Train\",\n" +
            "    \"estimatedTime\": \"2 hours\",\n" +
            "    \"averageCost\": 15,\n" +
            "    \"description\": \"Express train routing via central station\"\n" +
            "  }\n" +
            "]\n" +
            "Rules:\n" +
            "- Include 3-5 different transport modes (e.g., Train, Bus, Flight, Taxi/Rideshare, Ferry).\n" +
            "- Provide realistic estimates based on actual geography and distance.\n" +
            "- Costs should be in USD.\n" +
            "- Return ONLY the JSON array, nothing else.",
            origin, destination
        );

        try {
            String rawResponse = callAiApiWithRetry(prompt);
            String cleanJson = cleanJsonResponse(rawResponse);
            return objectMapper.readValue(cleanJson, new TypeReference<List<TransitOption>>() {});
        } catch (com.wanderwallet.exception.AiModelDecommissionedException | com.wanderwallet.exception.AiRateLimitException e) {
            log.error("Critical AI API error, cannot fallback cleanly. Error: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("AI API failed (Quota/Network). Returning fallback transit data. Error: {}", e.getMessage());
            return getFallbackTransitOptions(origin, destination);
        }
    }

    /**
     * Fallback mock data when the AI API fails due to quota limits.
     */
    private List<TransitOption> getFallbackTransitOptions(String origin, String destination) {
        List<TransitOption> fallback = new ArrayList<>();
        
        fallback.add(new TransitOption("Flight", "2.5 hours", 150.0, "Direct flight from " + origin + " to " + destination));
        fallback.add(new TransitOption("Train", "6 hours", 65.0, "Scenic train route with comfortable seating"));
        fallback.add(new TransitOption("Bus", "8.5 hours", 35.0, "Overnight express bus service"));
        fallback.add(new TransitOption("Car Rental", "7 hours", 80.0, "Drive yourself via the main highway"));
        
        return fallback;
    }

    /**
     * Calls the AI API with retry logic for 429 rate limits.
     */
    private String callAiApiWithRetry(String prompt) {
        Exception lastException = null;

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                String response;
                if ("gemini".equalsIgnoreCase(aiProvider)) {
                    response = callGeminiApi(prompt);
                } else if ("groq".equalsIgnoreCase(aiProvider)) {
                    response = callGroqApi(prompt);
                } else {
                    response = callOpenAiApi(prompt);
                }

                if (response != null && !response.isEmpty()) {
                    return response;
                }
                throw new RuntimeException("Empty response from AI API");

            } catch (Exception e) {
                lastException = e;
                if (e instanceof com.wanderwallet.exception.AiModelDecommissionedException) {
                    throw e; // do not retry
                }
                String msg = e.getMessage() != null ? e.getMessage() : "";
                boolean isRateLimit = (e instanceof com.wanderwallet.exception.AiRateLimitException) || msg.contains("429") || msg.contains("RATE_LIMIT") || msg.contains("RESOURCE_EXHAUSTED");

                if (isRateLimit && attempt < MAX_RETRIES) {
                    log.warn("AI API rate limited. Waiting {}ms before retry (attempt {}/{})",
                            RETRY_DELAY_MS, attempt, MAX_RETRIES);
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                } else if (!isRateLimit) {
                    throw e;
                }
            }
        }
        throw new com.wanderwallet.exception.AiRateLimitException("AI API still rate-limited after " + MAX_RETRIES +
                " retries. Please wait a minute and try again.", lastException);
    }

    private String callGeminiApi(String prompt) {
        String requestBody = String.format("""
            {
              "contents": [{ "parts": [{ "text": "%s" }] }],
              "generationConfig": {
                "temperature": 0.7,
                "maxOutputTokens": 2048
              }
            }
            """, escapeJson(prompt));

        String response = webClient.post()
                .uri(apiUrl + "?key=" + apiKey)
                .header("Content-Type", "application/json")
                .bodyValue(requestBody)
                .exchangeToMono(clientResponse -> {
                    HttpStatusCode status = clientResponse.statusCode();
                    if (status.value() == 429) {
                        return clientResponse.bodyToMono(String.class).map(body -> "RATE_LIMITED:" + body);
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        if (response != null && response.startsWith("RATE_LIMITED:")) {
            throw new com.wanderwallet.exception.AiRateLimitException("429 RATE_LIMIT: " + response);
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("candidates").get(0)
                    .path("content").path("parts").get(0)
                    .path("text").asText();
        } catch (Exception e) {
            log.error("Failed to parse Gemini response: {}", response);
            throw new RuntimeException("Failed to parse Gemini API response");
        }
    }

    private String callOpenAiApi(String prompt) {
        String requestBody = String.format("""
            {
              "model": "gpt-4o-mini",
              "messages": [
                { "role": "system", "content": "You are a transit advisor. Respond only with valid JSON." },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.7,
              "max_tokens": 2048
            }
            """, escapeJson(prompt));

        String response = webClient.post()
                .uri(apiUrl)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(requestBody)
                .exchangeToMono(clientResponse -> {
                    HttpStatusCode status = clientResponse.statusCode();
                    if (status.value() == 429) {
                        return clientResponse.bodyToMono(String.class).map(body -> "RATE_LIMITED:" + body);
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        if (response != null && response.startsWith("RATE_LIMITED:")) {
            throw new com.wanderwallet.exception.AiRateLimitException("429 RATE_LIMIT: " + response);
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("choices").get(0)
                    .path("message").path("content").asText();
        } catch (Exception e) {
            log.error("Failed to parse OpenAI response: {}", response);
            throw new RuntimeException("Failed to parse OpenAI API response");
        }
    }

    private String callGroqApi(String prompt) {
        String requestBody = String.format("""
            {
              "model": "llama-3.3-70b-versatile",
              "messages": [
                { "role": "system", "content": "You are a transit advisor. Respond only with valid JSON." },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.7,
              "max_tokens": 2048
            }
            """, escapeJson(prompt));

        String response = webClient.post()
                .uri(apiUrl)
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .bodyValue(requestBody)
                .exchangeToMono(clientResponse -> {
                    HttpStatusCode status = clientResponse.statusCode();
                    if (status.value() == 429) {
                        return clientResponse.bodyToMono(String.class).map(body -> "RATE_LIMITED:" + body);
                    }
                    if (status.isError()) {
                        return clientResponse.bodyToMono(String.class).map(body -> {
                            if (body.contains("model_decommissioned")) {
                                throw new com.wanderwallet.exception.AiModelDecommissionedException("Groq API model decommissioned: " + body);
                            }
                            throw new com.wanderwallet.exception.AiApiException("Groq API error " + status.value() + ": " + body);
                        });
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        if (response != null && response.startsWith("RATE_LIMITED:")) {
            throw new com.wanderwallet.exception.AiRateLimitException("429 RATE_LIMIT: " + response);
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("choices").get(0)
                    .path("message").path("content").asText();
        } catch (Exception e) {
            log.error("Failed to parse Groq response: {}", response);
            throw new RuntimeException("Failed to parse Groq API response");
        }
    }

    private String cleanJsonResponse(String raw) {
        String cleaned = raw.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
