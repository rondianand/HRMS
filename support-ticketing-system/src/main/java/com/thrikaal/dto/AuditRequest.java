package com.thrikaal.dto;

import jakarta.persistence.Column;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditRequest {

    private String level;
    private String user;
    private String role;

    private String action;
    
    private String module;
    private String entity;
    private String entityId;

    private String ipAddress;
    private String serviceName;

    @Column(length = 1000)
    private String message;

    @Column(columnDefinition = "TEXT")
    private String details;

}



