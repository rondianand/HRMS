package com.thrikaal.dto;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskAnalyticsResponse {

	private long completed;
	private long inProgress;
	private long assigned;

	private double completedPercentage;
	private double inProgressPercentage;
	private double assignedPercentage;
}