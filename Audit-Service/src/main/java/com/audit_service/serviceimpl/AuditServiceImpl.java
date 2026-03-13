
package com.audit_service.serviceimpl;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.audit_service.DTO.AuditRequest;
import com.audit_service.entity.AuditLog;
import com.audit_service.repository.AuditLogRepository;
import com.audit_service.security.CurrentUser;
import com.audit_service.service.AuditService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

	private final AuditLogRepository repo;

	// ================= SAVE AUDIT =================
	@Override
	public void save(AuditRequest r) {

		AuditLog log = AuditLog.builder().timestamp(LocalDateTime.now()).level(r.getLevel()).user(r.getUser())
				.role(r.getRole()).action(r.getAction()).message(r.getMessage()).module(r.getModule())
				.entity(r.getEntity()).entityId(r.getEntityId()).ipAddress(r.getIpAddress())
				.serviceName(r.getServiceName()).details(r.getDetails()).build();

		repo.save(log);
	}

	// ================= ADMIN FILTERS =================
	@Override
	public Page<AuditLog> getAudits(String user, String module, String level,
	                                String search, LocalDateTime from,
	                                LocalDateTime to, Pageable pageable) {

	    CurrentUser currentUser = CurrentUser.getCurrentUser();

	    boolean isSuperAdmin = currentUser.getAuthorities().stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"));

	    boolean isAdmin = currentUser.getAuthorities().stream()
	            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

	    Specification<AuditLog> spec = (root, query, cb) -> {

	        Predicate p = cb.conjunction();

	        // 🔐 ROLE BASED RESTRICTION (ONLY THIS PART ADDED)

	        if (!isSuperAdmin && isAdmin) {
	            // ADMIN → see ADMIN + EMPLOYEE logs
	            p = cb.and(p, root.get("role").in("ADMIN", "EMPLOYEE"));
	        }

	        

	        // SUPER_ADMIN → no restriction


	        // ===== YOUR EXISTING FILTERS (UNCHANGED) =====

	        if (user != null && !user.isBlank()) {
	            p = cb.and(p,
	                    cb.like(cb.lower(root.get("user")),
	                            "%" + user.toLowerCase() + "%"));
	        }

	        if (module != null && !module.isBlank()) {
	            p = cb.and(p, cb.equal(root.get("module"), module));
	        }

	        if (level != null && !level.isBlank() && !"ALL".equalsIgnoreCase(level)) {
	            p = cb.and(p, cb.equal(root.get("level"), level));
	        }

	        if (search != null && !search.isBlank()) {
	            String s = "%" + search.toLowerCase() + "%";
	            p = cb.and(p,
	                    cb.or(
	                            cb.like(cb.lower(root.get("message")), s),
	                            cb.like(cb.lower(root.get("user")), s),
	                            cb.like(cb.lower(root.get("ipAddress")), s)
	                    )
	            );
	        }

	        if (from != null) {
	            p = cb.and(p,
	                    cb.greaterThanOrEqualTo(root.get("timestamp"), from));
	        }

	        if (to != null) {
	            p = cb.and(p,
	                    cb.lessThanOrEqualTo(root.get("timestamp"), to));
	        }

	        return p;
	    };

	    return repo.findAll(spec, pageable);
	}

	// ================= EMPLOYEE VIEW =================
	@Override
	public Page<AuditLog> getAuditsForUser(String employeeId, Pageable pageable) {
		return repo.findAll((root, query, cb) -> cb.equal(root.get("user"), employeeId), pageable);
	}
}
