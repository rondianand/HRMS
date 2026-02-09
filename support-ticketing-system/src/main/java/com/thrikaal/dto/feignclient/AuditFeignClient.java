package com.thrikaal.dto.feignclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.thrikaal.dto.AuditRequest;




@FeignClient(name = "audit-service")
public interface AuditFeignClient {

    @PostMapping("/api/audit-log/log")
    void logAudit(@RequestBody AuditRequest request);
}
