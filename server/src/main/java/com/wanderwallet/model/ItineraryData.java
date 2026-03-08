package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Wraps the complete AI-generated itinerary:
 * a budget breakdown and a day-by-day timeline.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItineraryData {

    private BudgetBreakdown budgetBreakdown;

    private java.util.List<TimelineDay> timeline;
}
