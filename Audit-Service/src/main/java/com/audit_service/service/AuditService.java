package com.audit_service.service;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.audit_service.DTO.AuditRequest;
import com.audit_service.entity.AuditLog;

public interface AuditService {

    void save(AuditRequest request);

    // Admin / UI filters
    Page<AuditLog> getAudits(
            String user,
            String module,
            String level,
            String search,
            LocalDateTime from,
            LocalDateTime to,
            Pageable pageable
    );

    // Employee view
    Page<AuditLog> getAuditsForUser(
            String employeeId,
            Pageable pageable
    );
}
