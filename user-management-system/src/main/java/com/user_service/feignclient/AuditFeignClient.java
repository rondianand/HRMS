package com.user_service.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.user_service.DTO.AuditRequest;

@FeignClient(name = "audit-service")
public interface AuditFeignClient {

    @PostMapping("/api/audit-log/log")
    void logAudit(@RequestBody AuditRequest request);
}
