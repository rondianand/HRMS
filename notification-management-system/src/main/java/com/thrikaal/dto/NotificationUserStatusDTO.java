package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationUserStatusDTO {
	private String employeeId;
	private boolean readStatus;
}