package com.attendance_service.DTOs;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceCheckInRequestDTO {
	private Double latitude;
	private Double longitude;
	private String locationName;
}
