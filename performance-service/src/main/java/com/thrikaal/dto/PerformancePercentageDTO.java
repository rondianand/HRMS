package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PerformancePercentageDTO {

	private LeaveAnalyticsResponse leaveAnalyticsResponse;
	private AttendanceAnayticsResponse attendanceAnayticsResponse;
	private TaskAnalyticsResponse taskAnalyticsResponse;
	private ProjectAnalyticsResponse projectAnalyticsResponse;
}
