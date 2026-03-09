package com.wanderwallet.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wanderwallet.agent.TravelPlannerAgent;
import com.wanderwallet.model.BudgetBreakdown;
import com.wanderwallet.model.ItineraryData;
import com.wanderwallet.model.TimelineDay;
import com.wanderwallet.model.TimelineEvent;
import com.wanderwallet.util.JsonResponseUtil;
import com.wanderwallet.util.PromptLoader;
import com.wanderwallet.util.RetryHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * AI-powered travel planning service.
 * Core business logic for generating complete trip itineraries.
 * Delegates API calls to TravelPlannerAgent.
 *
 * Data Flow:
 *   TripController -> AiTravelPlannerService -> TravelPlannerAgent -> AI API -> ItineraryData
 */
@Service
public class AiTravelPlannerService {

    private static final Logger log = LoggerFactory.getLogger(AiTravelPlannerService.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final TravelPlannerAgent travelPlannerAgent;
    private final PromptLoader promptLoader;

    public AiTravelPlannerService(TravelPlannerAgent travelPlannerAgent, PromptLoader promptLoader) {
        this.travelPlannerAgent = travelPlannerAgent;
        this.promptLoader = promptLoader;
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
        // Load prompt template and format with parameters
        String promptTemplate = promptLoader.loadPrompt("travel_planner_prompt.txt");
        String prompt = String.format(promptTemplate, days, city, budget, budget, days);

        try {
            // Call AI API with retry logic
            String rawResponse = RetryHandler.executeWithRetry(() ->
                travelPlannerAgent.callAiApi(prompt)
            );

            String cleanJson = JsonResponseUtil.cleanJsonResponse(rawResponse);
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
}
