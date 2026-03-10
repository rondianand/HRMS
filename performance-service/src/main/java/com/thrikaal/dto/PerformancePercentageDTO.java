package com.thrikaal.dto;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
