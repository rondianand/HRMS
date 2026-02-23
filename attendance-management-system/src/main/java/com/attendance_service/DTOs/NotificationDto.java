package com.attendance_service.DTOs;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDto {
	private String employeeId;
	private String createdBy;
	private String message;
	private String title;
}