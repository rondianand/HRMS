package com.examployee_hub.DTO;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserStatusDTO {
	private String employeeId;
	private boolean active;
	private String terminationReason;
	private LocalDateTime terminatedAt;
}
