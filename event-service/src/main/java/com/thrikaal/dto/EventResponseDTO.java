package com.thrikaal.dto;



import com.thrikaal.enums.EventCategory;
import com.thrikaal.enums.EventPriority;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class EventResponseDTO {
    private String title;
    private String description;

    private LocalDate startDate;
    private LocalTime startTime;

    private LocalDate endDate;
    private LocalTime endTime;

    private EventPriority priority;
    private EventCategory category;
}
