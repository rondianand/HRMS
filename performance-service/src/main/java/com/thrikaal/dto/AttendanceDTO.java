package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceDTO {
	private String employeeId;
	private double attendancePercentage;
}