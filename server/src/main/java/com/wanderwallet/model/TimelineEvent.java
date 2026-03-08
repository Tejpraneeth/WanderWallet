package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A single event within a day's timeline.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimelineEvent {

    private String time;
    private String description;
    private Double cost;
}
