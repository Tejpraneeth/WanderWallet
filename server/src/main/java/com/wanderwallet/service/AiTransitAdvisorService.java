package com.wanderwallet.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanderwallet.agent.TransitAdvisorAgent;
import com.wanderwallet.model.TransitOption;
import com.wanderwallet.util.JsonResponseUtil;
import com.wanderwallet.util.PromptLoader;
import com.wanderwallet.util.RetryHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-powered transit advisor service.
 * Core business logic for getting transit options between two locations.
 * Delegates API calls to TransitAdvisorAgent.
 *
 * Data Flow:
 *   TransitController -> AiTransitAdvisorService -> TransitAdvisorAgent -> AI API -> List<TransitOption>
 */
@Service
public class AiTransitAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(AiTransitAdvisorService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final TransitAdvisorAgent transitAdvisorAgent;
    private final PromptLoader promptLoader;

    public AiTransitAdvisorService(TransitAdvisorAgent transitAdvisorAgent, PromptLoader promptLoader) {
        this.transitAdvisorAgent = transitAdvisorAgent;
        this.promptLoader = promptLoader;
    }

    /**
     * Gets transit options between two locations using AI.
     */
    public List<TransitOption> getTransitOptions(String origin, String destination) {
        // Load prompt template and format with parameters
        String promptTemplate = promptLoader.loadPrompt("transit_advisor_prompt.txt");
        String prompt = String.format(promptTemplate, origin, destination);

        try {
            // Call AI API with retry logic
            String rawResponse = RetryHandler.executeWithRetry(() ->
                transitAdvisorAgent.callAiApi(prompt)
            );

            String cleanJson = JsonResponseUtil.cleanJsonResponse(rawResponse);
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
}
