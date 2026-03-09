package com.wanderwallet.dto;

import lombok.Data;

/**
 * Request body for creating a new trip via the AI planner.
 */
@Data
public class TripRequest {
    private String destination;
    private Integer days;
    private Double budget;
}

