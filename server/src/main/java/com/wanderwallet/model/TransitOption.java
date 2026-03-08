package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents a single transit option returned by the AI Transit Advisor.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransitOption {

    private String mode;
    private String estimatedTime;
    private Double averageCost;
    private String description;
}
