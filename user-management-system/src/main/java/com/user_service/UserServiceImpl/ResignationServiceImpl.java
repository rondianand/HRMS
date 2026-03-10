package com.user_service.UserServiceImpl;

import com.user_service.DTO.AuditRequest;
import com.user_service.DTO.ResignationRequestDTO;
import com.user_service.DTO.ResignationResponseDTO;
import com.user_service.Entity.Resignation;
import com.user_service.Entity.User;
import com.user_service.Repo.ResignationRepository;
import com.user_service.Repo.UserRepository;
import com.user_service.Service.ResignationService;
import com.user_service.feignclient.AuditFeignClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResignationServiceImpl implements ResignationService {

    private final ResignationRepository resignationRepository;
    private final UserRepository userRepository;
    private final AuditFeignClient auditFeignClient;

    // ================= CURRENT USER =================
    private User getCurrentUser() {

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new NoSuchElementException("Current user not found"));
    }

    // ================= AUDIT HELPER =================
    private void sendAudit(String level,
                           String action,
                           String message,
                           String entity,
                           String entityId,
                           String status) {

        try {

            User currentUser = getCurrentUser();

            auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level(level)
                            .user(currentUser.getEmployeeId())
                            .role(currentUser.getRole().getName())
                            .action(action)
                            .message(message)
                            .module("RESIGNATION")
                            .entity(entity)
                            .entityId(entityId)
                            .serviceName("user-service")
                            .details("{\"status\":\"" + status + "\"}")
                            .build()
            );

        } catch (Exception ex) {
            log.warn("Audit failed for {}", action);
        }
    }

    // ================= APPLY RESIGNATION =================
    @Override
    @Transactional
    public ResignationResponseDTO applyResignation(String employeeId,
                                                   ResignationRequestDTO request,
                                                   MultipartFile file) {

        try {

            if (resignationRepository.existsByEmployeeIdAndStatus(employeeId, "PENDING_ADMIN")) {
            	throw new IllegalStateException("Already have a pending resignation");
            }

            Resignation resignation = Resignation.builder()
                    .employeeId(employeeId)
                    .resignationDate(request.getResignationDate())
                    .lastWorkingDate(request.getLastWorkingDate())
                    .noticePeriod(request.getNoticePeriod())
                    .reason(request.getReason())
                    .detailedReason(request.getDetailedReason())
                    .contactEmail(request.getContactEmail())
                    .contactPhone(request.getContactPhone())
                    .fileName(file.getOriginalFilename())
                    .fileType(file.getContentType())
                    .document(file.getBytes())
                    .status("PENDING_ADMIN")
                    .createdAt(LocalDateTime.now())
                    .build();

            resignationRepository.save(resignation);

            sendAudit(
                    "CREATE",
                    "APPLY_RESIGNATION",
                    "Resignation applied",
                    "Resignation",
                    resignation.getId().toString(),
                    "PENDING_ADMIN"
            );

            return mapToDTO(resignation);

        } catch (IOException e) {
        	throw new IllegalStateException("File upload failed", e);
        }
    }

    // ================= APPROVE =================
    @Override
    @Transactional
    public void approveResignation(Long id, String approverId) {

        Resignation resignation = resignationRepository.findById(id)
        		.orElseThrow(() -> new NoSuchElementException("Resignation not found"));

        if ("APPROVED".equals(resignation.getStatus()) ||
                "REJECTED".equals(resignation.getStatus())) {
        	throw new IllegalStateException("Already processed");
        }

        User employee = userRepository
                .findByEmployeeId(resignation.getEmployeeId())
                .orElseThrow(() -> new NoSuchElementException("Employee not found"));

        User approver = userRepository
                .findByEmployeeId(approverId)
                .orElseThrow(() -> new NoSuchElementException("Approver not found"));

        String employeeRole = employee.getRole().getName();
        String approverRole = approver.getRole().getName();

        // ================= EMPLOYEE RESIGNATION =================
        if ("EMPLOYEE".equalsIgnoreCase(employeeRole)) {

            if ("ADMIN".equalsIgnoreCase(approverRole)
                    && "PENDING_ADMIN".equals(resignation.getStatus())) {

                if (employee.getCreatedBy() == null ||
                        !employee.getCreatedBy().getEmployeeId().equals(approverId)) {
                	throw new SecurityException("Only creator ADMIN can approve this");
                }

                resignation.setStatus("PENDING_SUPER_ADMIN");
                resignation.setApprovedBy(approverId);
                resignation.setApprovedAt(LocalDateTime.now());

                resignationRepository.save(resignation);

                sendAudit(
                        "APPROVE",
                        "ADMIN_APPROVED_RESIGNATION",
                        "Admin approved resignation, sent to Super Admin",
                        "Resignation",
                        id.toString(),
                        "PENDING_SUPER_ADMIN"
                );

                return;
            }

            if ("SUPER_ADMIN".equalsIgnoreCase(approverRole)
                    && "PENDING_SUPER_ADMIN".equals(resignation.getStatus())) {

                resignation.setStatus("APPROVED");
                resignation.setApprovedBy(approverId);
                resignation.setApprovedAt(LocalDateTime.now());

                resignationRepository.save(resignation);

                employee.setActive(false);
                userRepository.save(employee);

                sendAudit(
                        "APPROVE",
                        "SUPER_ADMIN_APPROVED_RESIGNATION",
                        "Super Admin approved resignation and user deactivated",
                        "Resignation",
                        id.toString(),
                        "APPROVED"
                );

                return;
            }

            throw new IllegalStateException("Invalid approval stage");
        }

        // ================= ADMIN RESIGNATION =================
        if ("ADMIN".equalsIgnoreCase(employeeRole)) {

            if (!"SUPER_ADMIN".equalsIgnoreCase(approverRole)) {
            	throw new SecurityException("Only SUPER_ADMIN can approve ADMIN resignation");
            }

            resignation.setStatus("APPROVED");
            resignation.setApprovedBy(approverId);
            resignation.setApprovedAt(LocalDateTime.now());

            resignationRepository.save(resignation);

            employee.setActive(false);
            userRepository.save(employee);

            sendAudit(
                    "APPROVE",
                    "ADMIN_RESIGNATION_APPROVED",
                    "Super Admin approved Admin resignation",
                    "Resignation",
                    id.toString(),
                    "APPROVED"
            );

            return;
        }

        throw new IllegalStateException("Unsupported resignation flow");
    }

    // ================= REJECT =================
    @Override
    @Transactional
    public void rejectResignation(Long id, String approverId) {

        Resignation resignation = resignationRepository.findById(id)
        		.orElseThrow(() -> new NoSuchElementException("Resignation not found"));

        if ("APPROVED".equals(resignation.getStatus()) ||
                "REJECTED".equals(resignation.getStatus())) {
        	throw new IllegalStateException("Already processed");
        }

        userRepository.findByEmployeeId(approverId)
                .orElseThrow(() -> new NoSuchElementException("Approver not found"));

        resignation.setStatus("REJECTED");
        resignation.setApprovedBy(approverId);
        resignation.setApprovedAt(LocalDateTime.now());

        resignationRepository.save(resignation);

        sendAudit(
                "REJECT",
                "REJECT_RESIGNATION",
                "Resignation rejected",
                "Resignation",
                id.toString(),
                "REJECTED"
        );
    }

    // ================= GET ALL =================
    @Override
    @Transactional(readOnly = true)
    public List<ResignationResponseDTO> getAllResignations() {

        User currentUser = getCurrentUser();
        String role = currentUser.getRole().getName();

        List<Resignation> resignations;

        if ("ADMIN".equalsIgnoreCase(role)) {

            List<User> employees =
                    userRepository.findByCreatedByAndRole_NameAndActiveTrue(
                            currentUser, "EMPLOYEE");

            List<String> ids = employees.stream()
                    .map(User::getEmployeeId)
                    .toList();

            resignations = resignationRepository.findByEmployeeIdIn(ids);

        }
        else if ("SUPER_ADMIN".equalsIgnoreCase(role)) {

            List<User> managers =
                    userRepository.findByRole_NameInAndActiveTrue(
                            List.of("ADMIN", "PROJECT_MANAGER"));

            List<String> ids = managers.stream()
                    .map(User::getEmployeeId)
                    .toList();

            resignations = resignationRepository.findByEmployeeIdIn(ids);

        }
        else {
        	throw new SecurityException("Not authorized");
        }

        return resignations.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

  
 // ================= DTO MAPPING =================
    private ResignationResponseDTO mapToDTO(Resignation r) {

        String approvedById = null;
        String approvedByName = null;
        String approvedByEmail = null;

        // ================= APPROVER LOGIC =================

        if ("PENDING_ADMIN".equals(r.getStatus())) {

            User employee = userRepository
                    .findByEmployeeId(r.getEmployeeId())
                    .orElse(null);

            if (employee != null && employee.getCreatedBy() != null) {

                User admin = employee.getCreatedBy();

                approvedById = admin.getEmployeeId();
                approvedByName = admin.getFirstName() + " " + admin.getLastName();
                approvedByEmail = admin.getEmail();
            }
        }

//        else if ("PENDING_SUPER_ADMIN".equals(r.getStatus())) {
//
//            User superAdmin = userRepository
//                    .findByRole_Name("SUPER_ADMIN")
//                    .orElse(null);
//
//            if (superAdmin != null) {
//
//                approvedById = superAdmin.getEmployeeId();
//                approvedByName = superAdmin.getFirstName() + " " + superAdmin.getLastName();
//                approvedByEmail = superAdmin.getEmail();
//            }
//        }
        else if ("PENDING_SUPER_ADMIN".equals(r.getStatus())) {

            if (r.getApprovedBy() != null) {

                User admin = userRepository
                        .findByEmployeeId(r.getApprovedBy())
                        .orElse(null);

                if (admin != null) {

                    approvedById = admin.getEmployeeId();
                    approvedByName = admin.getFirstName() + " " + admin.getLastName();
                    approvedByEmail = admin.getEmail();
                }
            }
        }

        else if (r.getApprovedBy() != null) {

            User approver = userRepository
                    .findByEmployeeId(r.getApprovedBy())
                    .orElse(null);

            if (approver != null) {

                approvedById = approver.getEmployeeId();
                approvedByName = approver.getFirstName() + " " + approver.getLastName();
                approvedByEmail = approver.getEmail();
            }
        }

        return ResignationResponseDTO.builder()
                .id(r.getId())
                .employeeId(r.getEmployeeId())
                .resignationDate(r.getResignationDate())
                .lastWorkingDate(r.getLastWorkingDate())
                .noticePeriod(r.getNoticePeriod())
                .reason(r.getReason())
                .detailedReason(r.getDetailedReason())
                .contactEmail(r.getContactEmail())
                .contactPhone(r.getContactPhone())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .approvedBy(approvedById)
                .approvedByName(approvedByName)
                .approvedByEmail(approvedByEmail)
                .build();
    }

    // ================= MY RESIGNATIONS =================
    @Override
    @Transactional
    public List<ResignationResponseDTO> getMyResignations(String employeeId) {

        return resignationRepository.findByEmployeeId(employeeId)
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    // ================= PENDING FOR APPROVER =================
    @Override
    @Transactional(readOnly = true)
    public List<ResignationResponseDTO> getPendingResignationsForApprover(String approverId) {

        User approver = userRepository.findByEmployeeId(approverId)
        		.orElseThrow(() -> new NoSuchElementException("Approver not found"));

        String role = approver.getRole().getName();

        List<Resignation> resignations;

        if ("ADMIN".equalsIgnoreCase(role)) {

            List<User> employees =
                    userRepository.findByCreatedByAndRole_NameAndActiveTrue(
                            approver, "EMPLOYEE");

            List<String> ids = employees.stream()
                    .map(User::getEmployeeId)
                    .toList();

            resignations =
                    resignationRepository.findByEmployeeIdInAndStatus(ids, "PENDING_ADMIN");

        }
        else if ("SUPER_ADMIN".equalsIgnoreCase(role)) {

            List<User> managers =
                    userRepository.findByRole_NameInAndActiveTrue(
                            List.of("ADMIN", "PROJECT_MANAGER","EMPLOYEE"));

            List<String> ids = managers.stream()
                    .map(User::getEmployeeId)
                    .toList();

            resignations = resignationRepository.findByEmployeeIdInAndStatusIn( ids,List.of("PENDING_SUPER_ADMIN", "PENDING_ADMIN"));

        }
        else {
        	throw new SecurityException("Not authorized");
        }

        return resignations.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }
}