package com.thrikaal.dto;

import com.thrikaal.enums.EventCategory;
import com.thrikaal.enums.EventPriority;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EventResponseDTO {
	private Long id;
	private String title;
	private String description;

	private LocalDate startDate;
	private LocalTime startTime;

	private LocalDate endDate;
	private LocalTime endTime;

	private EventPriority priority;
	private EventCategory category;
	
	private String meetingLink;
	
	private List<String> employeeIds;
}