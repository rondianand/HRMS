package com.examployee_hub.DTO;

import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditRequest {
	private String level;
	private String user;
	private String role;
	private String action;
	private String message;
	private String module;
	private String entity;
	private String entityId;
	private String ipAddress;
	private String serviceName;
	private String details;
}
