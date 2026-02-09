package com.examployee_hub.feignclients;




import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import com.examployee_hub.DTO.AuditRequest;



@FeignClient(name = "audit-service")
public interface AuditFeignClient {

    @PostMapping("/api/audit-log/log")
    void logAudit(@RequestBody AuditRequest request);
}
