package com.audit_service.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Time
    private LocalDateTime timestamp;

    // Level: LOGIN, SECURITY, CREATE, UPDATE, DELETE, ERROR
    private String level;

    // Who performed action
    private String user;          // employeeId or username
    private String role;

    // What happened
    private String action;        // LOGIN_SUCCESS, CREATE_EMPLOYEE
    private String message;       // Human readable

    // Context
    private String module;        // USER, LEAVE, ATTENDANCE
    private String entity;        // Employee, LeaveRequest
    private String entityId;

    // Tech details
    private String ipAddress;
    private String serviceName;

    // Extra JSON data
    @Column(columnDefinition = "TEXT")
    private String details;
}
