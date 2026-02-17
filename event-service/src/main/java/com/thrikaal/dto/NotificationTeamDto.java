package com.thrikaal.dto;

import java.util.Set;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NotificationTeamDto {

	private Set<String> employeeIds; 
	private String createdBy;
	private String message;
	private String title;
}
