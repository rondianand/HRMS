package com.examployee_hub.DTO;
 
 
import lombok.AllArgsConstructor;

import lombok.Builder;

import lombok.Getter;

import lombok.NoArgsConstructor;

import lombok.Setter;
 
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

    private String message;
 
    private String module;

    private String entity;

    private String entityId;
 
    private String ipAddress;

    private String serviceName;
 
    private String details;

}

 