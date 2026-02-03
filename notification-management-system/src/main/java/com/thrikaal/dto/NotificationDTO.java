package com.thrikaal.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDTO {

	private Long id; // Notification ID (from the database)
	private String employeeId; // The employee ID for the notification
	private String message; // The notification message
	private LocalDateTime timestamp; // The time of the notification
}
