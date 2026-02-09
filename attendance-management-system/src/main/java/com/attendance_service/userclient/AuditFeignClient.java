package com.attendance_service.userclient;

import com.attendance_service.DTOs.AuditRequest;


import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@FeignClient(name = "audit-service")
public interface AuditFeignClient {

    @PostMapping("/api/audit-log/log")
    void logAudit(@RequestBody AuditRequest request);
}

