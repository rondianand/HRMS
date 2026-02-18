package com.thrikaal.dto;

import java.util.Set;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NotificationTeamDto {
	private Set<String> employeeIds;
	private String createdBy;
	private String message;
	private String title;
}