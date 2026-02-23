package com.thrikaal.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EmployeeNotificationResponseDTO {

	private Long notificationId;
	private String title;
	private String message;
	private Long eventId;
	private LocalDate eventDate;
	private boolean readStatus;
	private LocalDateTime createdAt;
}