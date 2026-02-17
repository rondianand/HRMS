package com.user_service.DTO;

import lombok.Data;

@Data
public class NotificationDto {

	private String employeeId; 
	private String createdBy;
	private String message;
	private String title;
}
