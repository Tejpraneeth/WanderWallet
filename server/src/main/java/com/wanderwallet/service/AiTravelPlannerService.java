package com.wanderwallet.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanderwallet.model.ItineraryData;
import com.wanderwallet.model.TimelineDay;
import com.wanderwallet.model.TimelineEvent;
import com.wanderwallet.model.BudgetBreakdown;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-powered travel planning service.
 * Constructs a system prompt instructing the LLM to act as a travel agent,
 * then parses the strictly-formatted JSON response into typed Java objects.
 *
 * Data Flow:
 *   TripController -> AiTravelPlannerService -> AI API (Gemini/OpenAI) -> ItineraryData
 */
@Service
public class AiTravelPlannerService {

    private static final Logger log = LoggerFactory.getLogger(AiTravelPlannerService.class);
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

    public AiTravelPlannerService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    /**
     * Generates a complete trip itinerary using AI.
     *
     * @param city   The destination city
     * @param days   Number of days for the trip
     * @param budget Total budget in USD
     * @return Parsed ItineraryData with budget breakdown and daily timeline
     */
    public ItineraryData generateTrip(String city, int days, double budget) {
        String systemPrompt = String.format(
            "You are an expert travel planner. Create a detailed %d-day travel itinerary for %s " +
            "with a total budget of $%.2f USD. " +
            "You MUST respond with ONLY a valid, minified JSON object — no markdown, no explanation, no extra text. " +
            "The JSON MUST match this EXACT structure:\n" +
            "{\n" +
            "  \"budgetBreakdown\": { \"transport\": <number>, \"food\": <number>, \"activities\": <number> },\n" +
            "  \"timeline\": [\n" +
            "    {\n" +
            "      \"day\": 1,\n" +
            "      \"events\": [\n" +
            "        { \"time\": \"10:00 AM\", \"description\": \"Visit landmark\", \"cost\": 20 }\n" +
            "      ]\n" +
            "    }\n" +
            "  ]\n" +
            "}\n" +
            "Rules:\n" +
            "- The budget breakdown values MUST sum to approximately $%.2f.\n" +
            "- Include realistic events with accurate cost estimates.\n" +
            "- Cover all %d days in the timeline array.\n" +
            "- Each day should have 3-6 events with varied times from morning to evening.\n" +
            "- Return ONLY the JSON object, nothing else.",
            days, city, budget, budget, days
        );

        try {
            String rawResponse = callAiApiWithRetry(systemPrompt);
            String cleanJson = cleanJsonResponse(rawResponse);
            return objectMapper.readValue(cleanJson, ItineraryData.class);
        } catch (com.wanderwallet.exception.AiModelDecommissionedException | com.wanderwallet.exception.AiRateLimitException e) {
            log.error("Critical AI API error, cannot fallback cleanly. Error: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("AI API failed (Quota/Network). Returning realistic fallback data. Error: {}", e.getMessage());
            return getFallbackItinerary(city, days, budget);
        }
    }

    /**
     * Fallback mock data when the AI API fails due to quota limits (e.g. limit=0 in EU).
     */
    private ItineraryData getFallbackItinerary(String city, int days, double budget) {
        ItineraryData fallback = new ItineraryData();
        
        BudgetBreakdown breakdown = new BudgetBreakdown();
        breakdown.setTransport(budget * 0.3);
        breakdown.setFood(budget * 0.4);
        breakdown.setActivities(budget * 0.3);
        fallback.setBudgetBreakdown(breakdown);
        
        List<TimelineDay> timeline = new ArrayList<>();
        for (int i = 1; i <= days; i++) {
            TimelineDay day = new TimelineDay();
            day.setDay(i);
            
            List<TimelineEvent> events = new ArrayList<>();
            events.add(new TimelineEvent("09:00 AM", "Breakfast at a local cafe in " + city, 15.0));
            events.add(new TimelineEvent("10:30 AM", "Visit main city landmarks and explore", 25.0));
            events.add(new TimelineEvent("01:00 PM", "Lunch near the city center", 20.0));
            events.add(new TimelineEvent("03:00 PM", "Afternoon museum or cultural tour", 30.0));
            events.add(new TimelineEvent("07:00 PM", "Dinner at a highly-rated restaurant", 40.0));
            
            day.setEvents(events);
            timeline.add(day);
        }
        fallback.setTimeline(timeline);
        return fallback;
    }

    /**
     * Calls the AI API with retry logic for 429 rate limits.
     * Retries up to 3 times with a fixed 10-second delay between attempts.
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
                    throw e; // non-rate-limit error, fail immediately
                }
            }
        }
        throw new com.wanderwallet.exception.AiRateLimitException("AI API still rate-limited after " + MAX_RETRIES +
                " retries. Please wait a minute and try again.", lastException);
    }

    /** Call the Google Gemini API — handles 429 without throwing WebClientResponseException. */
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

        // Use exchangeToMono to handle 429 manually instead of letting retrieve() throw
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
                                throw new com.wanderwallet.exception.AiModelDecommissionedException("AI API model decommissioned: " + body);
                            }
                            throw new com.wanderwallet.exception.AiApiException("AI API error " + status.value() + ": " + body);
                        });
                    }
                    return clientResponse.bodyToMono(String.class);
                })
                .block();

        // Check for rate limit marker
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

    /** Call the OpenAI API. */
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

    /** Call the Groq API (OpenAI compatible). */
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

    /** Remove markdown code fences and whitespace from AI response. */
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

    /** Escape special characters for safe JSON string embedding. */
    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "\\r")
                   .replace("\t", "\\t");
    }
}
