package com.thrikaal.dto;

import lombok.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaskPerformanceDTO {
	private String employeeId;
	private int completedTasks;
	private int totalTasks;
	private double kpiPercentage;
	private double avgRating;
}