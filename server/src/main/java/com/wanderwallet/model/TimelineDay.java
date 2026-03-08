package com.wanderwallet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

/**
 * Represents a single day in the trip timeline.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimelineDay {

    private Integer day;
    private List<TimelineEvent> events;
}
