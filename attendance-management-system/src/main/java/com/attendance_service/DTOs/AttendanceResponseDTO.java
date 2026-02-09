package com.attendance_service.DTOs;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor // ✅ REQUIRED for mapper
@AllArgsConstructor // ✅ Good practice
public class AttendanceResponseDTO {

	private Long id;
	private LocalDate date;
	private LocalDateTime timeIn;
	private LocalDateTime timeOut;
	private String locationName;
	private String status;
	private String totalHours;
	
	private String employeeId;
}
