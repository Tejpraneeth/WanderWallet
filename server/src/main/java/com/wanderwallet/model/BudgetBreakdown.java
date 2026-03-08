package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Budget breakdown across spending categories.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BudgetBreakdown {

    private Double transport;
    private Double food;
    private Double activities;
}
