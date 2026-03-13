package com.thrikaal.dto;

import com.thrikaal.enums.NotificationPriority;
import com.thrikaal.enums.NotificationStatus;
import com.thrikaal.enums.TargetSelection;

import lombok.*;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NotificationResponseDTO {
	private Long id;
	private String title;
	private String message;

	private NotificationPriority priority;
	private TargetSelection targetSelection;

	private boolean active;
	private LocalDateTime createdAt;
	private NotificationStatus status;
	private long employeeCount;
}