package com.audit_service.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "audit_logs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private LocalDateTime timestamp;

	/** Level: LOGIN, SECURITY, CREATE, UPDATE, DELETE, ERROR */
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

	@Column(columnDefinition = "TEXT")
	private String details;
}