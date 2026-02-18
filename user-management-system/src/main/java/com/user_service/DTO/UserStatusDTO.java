package com.user_service.DTO;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserStatusDTO {
	private String employeeId;
	private boolean active;
	private LocalDateTime terminatedAt;
	private String terminationReason;
}