package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * MongoDB document representing a saved trip.
 * The itineraryData field holds the parsed AI-generated plan
 * (budget breakdown + daily timeline).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "trips")
public class Trip {

    @Id
    private String id;

    private String userId;

    private String destination;

    private Double totalBudget;

    private Integer days;

    /** Structured itinerary parsed from the AI response */
    private ItineraryData itineraryData;
}
