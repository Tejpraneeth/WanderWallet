package com.wanderwallet.agent;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanderwallet.exception.AiApiException;
import com.wanderwallet.exception.AiModelDecommissionedException;
import com.wanderwallet.exception.AiRateLimitException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles low-level AI API communication for travel planner requests.
 * Abstracts away the details of calling different AI providers.
 */
@Component
public class TravelPlannerAgent {

    private static final Logger log = LoggerFactory.getLogger(TravelPlannerAgent.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final WebClient webClient;

    @Value("${ai.api.key}")
    private String apiKey;

    @Value("${ai.api.url}")
    private String apiUrl;

    @Value("${ai.provider}")
    private String aiProvider;

    public TravelPlannerAgent(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Call the appropriate AI API based on provider configuration.
     */
    public String callAiApi(String prompt) {
        if ("gemini".equalsIgnoreCase(aiProvider)) {
            return callGeminiApi(prompt);
        } else if ("groq".equalsIgnoreCase(aiProvider)) {
            return callGroqApi(prompt);
        } else {
            return callOpenAiApi(prompt);
        }
    }

    private String callGeminiApi(String prompt) {
        String requestBody = String.format("""
            {
              "contents": [{ "parts": [{ "text": "%s" }] }],
              "generationConfig": {
                "temperature": 0.7,
                "maxOutputTokens": 4096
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
                    if (status.isError()) {
                        return clientResponse.bodyToMono(String.class).map(body -> {
                            if (body.contains("model_decommissioned")) {
                                throw new AiModelDecommissionedException("AI API model decommissioned: " + body);
                            }
                            throw new AiApiException("AI API error " + status.value() + ": " + body);
                        });
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        if (response != null && response.startsWith("RATE_LIMITED:")) {
            throw new AiRateLimitException("429 RATE_LIMIT: " + response);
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
                { "role": "system", "content": "You are a travel planning assistant. Respond only with valid JSON." },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.7,
              "max_tokens": 4096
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
            throw new AiRateLimitException("429 RATE_LIMIT: " + response);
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
                { "role": "system", "content": "You are a travel planning assistant. Respond only with valid JSON." },
                { "role": "user", "content": "%s" }
              ],
              "temperature": 0.7,
              "max_tokens": 4096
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
                                throw new AiModelDecommissionedException("Groq API model decommissioned: " + body);
                            }
                            throw new AiApiException("Groq API error " + status.value() + ": " + body);
                        });
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        if (response != null && response.startsWith("RATE_LIMITED:")) {
            throw new AiRateLimitException("429 RATE_LIMIT: " + response);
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

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}

