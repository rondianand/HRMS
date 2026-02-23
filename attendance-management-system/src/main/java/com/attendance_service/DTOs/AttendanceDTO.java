package com.attendance_service.DTOs;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceDTO {
	private String employeeId;
	private double attendancePercentage;
}
