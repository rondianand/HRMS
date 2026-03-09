package com.thrikaal.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
 
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceAnayticsResponse {
 
	private long presentDays;
	private long absentDays;
	private double attendancePercentage;
}