package com.thrikaal.dto;

import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class NotificationTeamDto {

	private Set<String> employeeIds; 
	private String createdBy;
	private String message;
	private String title;
}
