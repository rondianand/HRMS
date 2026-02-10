package com.audit_service.Controller;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.audit_service.DTO.AuditRequest;
import com.audit_service.entity.AuditLog;
import com.audit_service.repository.AuditLogRepository;
import com.audit_service.service.AuditService;

import lombok.RequiredArgsConstructor;
@RestController
@RequestMapping("/api/audit-log")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;
    private final AuditLogRepository auditLogRepository;

    // 🔹 Called by other services
    @PostMapping("/log")
    public ResponseEntity<Void> logAudit(
            @RequestBody AuditRequest request) {

        auditService.save(request);
        return ResponseEntity.ok().build();
    }
 // 🔐 Admin dashboard
    @GetMapping("/admin")
    public Page<AuditLog> getAdminAudits(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String user,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) LocalDateTime from,
            @RequestParam(required = false) LocalDateTime to
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "timestamp")
        );

        return auditService.getAudits(
                user, module, level, search, from, to, pageable
        );
    }


}
