package com.user_service.UserServiceImpl;

import com.user_service.DTO.AuditRequest;
import com.user_service.DTO.NotificationDto;
import com.user_service.DTO.ResignationRequestDTO;
import com.user_service.DTO.ResignationResponseDTO;
import com.user_service.Entity.Resignation;
import com.user_service.Entity.User;
import com.user_service.Repo.ResignationRepository;
import com.user_service.Repo.UserRepository;
import com.user_service.Service.ResignationService;
import com.user_service.feignclient.AuditFeignClient;
import com.user_service.feignclient.NotificationClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResignationServiceImpl implements ResignationService {

    private final ResignationRepository resignationRepository;
    private final UserRepository userRepository;
    private final AuditFeignClient auditFeignClient;
    private final NotificationClient notificationClient;
    private final EmailServiceImpl emailService;

    // ================= CURRENT USER =================
    private User getCurrentUser() {

        String email = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Current user not found"));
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
                throw new RuntimeException("Already have a pending resignation");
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
            
            User employee = userRepository.findByEmployeeId(employeeId)
                    .orElseThrow(() -> new RuntimeException("Employee not found"));

            String currentEmployeeRole = employee.getRole().getName();
            
            List<User> admins=userRepository.findByRole_NameIgnoreCaseAndActiveTrue("ADMIN");
            
            
            List<User> superAdmins=userRepository.findByRole_NameIgnoreCaseAndActiveTrue("SUPER_ADMIN");
            
            
            String adminId = admins.stream()
                    .findFirst()
                    .map(User::getEmployeeId)
                    .orElseThrow(() -> new RuntimeException("Admin not found"));

            String superAdminId = superAdmins.stream()
                    .findFirst()
                    .map(User::getEmployeeId)
                    .orElseThrow(() -> new RuntimeException("Super Admin not found"));

            String receiverId = null;

            if ("EMPLOYEE".equalsIgnoreCase(currentEmployeeRole)) {
                receiverId = adminId;
            } else if ("ADMIN".equalsIgnoreCase(currentEmployeeRole)) {
                receiverId = superAdminId;
            }

            if (receiverId != null) {

                NotificationDto dto = new NotificationDto();
                dto.setCreatedBy(employeeId);
                dto.setEmployeeId(receiverId);
                dto.setMessage(request.getReason() + "\n" + request.getDetailedReason());
                dto.setTitle("Resignation Request - " + resignation.getStatus());

                notificationClient.createNotificationForServices(dto);
            }
            
            return mapToDTO(resignation);

        } catch (IOException e) {
            throw new RuntimeException("File upload failed");
        }
    }

    // ================= APPROVE =================
    @Override
    @Transactional
    public void approveResignation(Long id, String approverId) {

        Resignation resignation = resignationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Resignation not found"));

        if ("APPROVED".equals(resignation.getStatus()) ||
                "REJECTED".equals(resignation.getStatus())) {
            throw new RuntimeException("Already processed");
        }

        User employee = userRepository
                .findByEmployeeId(resignation.getEmployeeId())
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        User approver = userRepository
                .findByEmployeeId(approverId)
                .orElseThrow(() -> new RuntimeException("Approver not found"));

        String employeeRole = employee.getRole().getName();
        String approverRole = approver.getRole().getName();
        
        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(approverId);

        // ================= EMPLOYEE RESIGNATION =================
        if ("EMPLOYEE".equalsIgnoreCase(employeeRole)) {

            if ("ADMIN".equalsIgnoreCase(approverRole)
                    && "PENDING_ADMIN".equals(resignation.getStatus())) {

                if (employee.getCreatedBy() == null ||
                        !employee.getCreatedBy().getEmployeeId().equals(approverId)) {
                    throw new RuntimeException("Only creator ADMIN can approve this");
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
                
             // Notify Super Admins
                List<User> superAdmins = userRepository.findByRole_NameIgnoreCaseAndActiveTrue("SUPER_ADMIN");
                if (!superAdmins.isEmpty()) {
                    notification.setEmployeeId(superAdmins.get(0).getEmployeeId());
                    notification.setTitle("Resignation Request Pending Approval");
                    notification.setMessage("Resignation by " + employee.getEmployeeId() +
                            " is pending your approval.");
                    notificationClient.createNotificationForServices(notification);
                }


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
                
                // Notify Employee
                notification.setEmployeeId(employee.getEmployeeId());
                notification.setTitle("Your Resignation Approved");
                notification.setMessage("Super Admin approved your resignation request.");
                notificationClient.createNotificationForServices(notification);
                
             // Send Email to Employee
                emailService.sendEmail(employee.getEmail(),
                        "Resignation Approved",
                        "Dear " + employee.getEmployeeId() + ",\n\nYour resignation has been approved by Admin.");

                // Notify the Admin who approved previously
                User admin = employee.getCreatedBy();
                if (admin != null) {
                    notification.setEmployeeId(admin.getEmployeeId());
                    notification.setTitle("Resignation Completed");
                    notification.setMessage("Resignation of " + employee.getEmployeeId() +
                            " has been approved by Super Admin.");
                    notificationClient.createNotificationForServices(notification);
                }

                return;
            }

            throw new RuntimeException("Invalid approval stage");
        }

        // ================= ADMIN RESIGNATION =================
        if ("ADMIN".equalsIgnoreCase(employeeRole)) {

            if (!"SUPER_ADMIN".equalsIgnoreCase(approverRole)) {
                throw new RuntimeException("Only SUPER_ADMIN can approve ADMIN resignation");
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
            
            // Notify Admin (optional)
            notification.setEmployeeId(employee.getEmployeeId());
            notification.setTitle("Your Resignation Approved");
            notification.setMessage("Super Admin approved your resignation request.");
            notificationClient.createNotificationForServices(notification);

            return;
        }

        throw new RuntimeException("Unsupported resignation flow");
    }

    // ================= REJECT =================
    @Override
    @Transactional
    public void rejectResignation(Long id, String approverId) {

        Resignation resignation = resignationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Resignation not found"));

        if ("APPROVED".equals(resignation.getStatus()) ||
                "REJECTED".equals(resignation.getStatus())) {
            throw new RuntimeException("Already processed");
        }

        User approver = userRepository.findByEmployeeId(approverId)
                .orElseThrow(() -> new RuntimeException("Approver not found"));

        User employee = userRepository.findByEmployeeId(resignation.getEmployeeId())
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        String employeeRole = employee.getRole().getName();
        String approverRole = approver.getRole().getName();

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
        
        // ================= NOTIFICATION =================
        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(approverId);

        if ("EMPLOYEE".equalsIgnoreCase(employeeRole)) {
            // Notify employee
            notification.setEmployeeId(employee.getEmployeeId());
            notification.setTitle("Resignation Rejected");
            notification.setMessage("Your resignation request was rejected by Admin.");
            notificationClient.createNotificationForServices(notification);

        } else if ("ADMIN".equalsIgnoreCase(employeeRole)) {
            // Notify Admin
            notification.setEmployeeId(employee.getEmployeeId());
            notification.setTitle("Resignation Rejected");
            notification.setMessage("Your resignation request was rejected by Super Admin.");
            notificationClient.createNotificationForServices(notification);
        }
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
            throw new RuntimeException("Not authorized");
        }

        return resignations.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    // ================= DTO MAPPING =================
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
                .orElseThrow(() -> new RuntimeException("Approver not found"));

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
            throw new RuntimeException("Not authorized");
        }

        return resignations.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }
}