<<<<<<< HEAD
//
//package com.thrikaal.service;
//
//import com.thrikaal.SecurityConfig.CurrentUser;
//import com.thrikaal.client.AuditFeignClient;
//import com.thrikaal.dto.AuditRequest;
//import com.thrikaal.dto.LeaveRequestDTO;
//import com.thrikaal.dto.LeaveResponseDTO;
//import com.thrikaal.entity.EmployeeLeaveBalance;
//import com.thrikaal.entity.LeaveRequest;
//import com.thrikaal.repo.EmployeeLeaveBalanceRepository;
//import com.thrikaal.repo.LeaveRequestRepository;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.web.multipart.MultipartFile;
//
//import java.io.IOException;
//import java.time.LocalDateTime;
//import java.time.temporal.ChronoUnit;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//@Slf4j
//public class LeaveRequestService {
//
//    private static final int MESSAGE_MAX_LENGTH = 255;
//    private static final int DETAILS_MAX_LENGTH = 2000;
//
//    @Autowired
//    private LeaveRequestRepository leaveRequestRepository;
//
//    @Autowired
//    private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;
//
//    @Autowired
//    private AuditFeignClient auditFeignClient;
//
//    // ================== APPLY FOR LEAVE ==================
//    public String applyForLeave(
//            LeaveRequestDTO leaveRequestDTO,
//            String employeeId,
//            MultipartFile attachment
//    ) throws IOException {
//
//        if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
//            throw new IllegalArgumentException("Start date and end date are required");
//        }
//
//        long duration =
//                ChronoUnit.DAYS.between(
//                        leaveRequestDTO.getStartDate(),
//                        leaveRequestDTO.getEndDate()
//                ) + 1;
//
//        if (duration <= 0) {
//            throw new IllegalArgumentException("End date must be after or equal to start date");
//        }
//
//        // Prevent overlapping leave requests
//        boolean exists = leaveRequestRepository.existsByEmployeeIdAndDateOverlap(
//                employeeId,
//                leaveRequestDTO.getStartDate(),
//                leaveRequestDTO.getEndDate()
//        );
//
//        if (exists) {
//            throw new IllegalArgumentException(
//                    "You already have a leave request overlapping with these dates"
//            );
//        }
//
//        // Check leave balance
//        String balanceStatus =
//                checkLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);
//
//        if (!"Sufficient balance".equals(balanceStatus)) {
//            return balanceStatus;
//        }
//
//        LeaveRequest leaveRequest = new LeaveRequest();
//        leaveRequest.setEmployeeId(employeeId);
//        leaveRequest.setCategory(leaveRequestDTO.getCategory());
//        leaveRequest.setStartDate(leaveRequestDTO.getStartDate());
//        leaveRequest.setEndDate(leaveRequestDTO.getEndDate());
//        leaveRequest.setReason(leaveRequestDTO.getReason());
//        leaveRequest.setAppliedDate(LocalDateTime.now());
//        leaveRequest.setStatus("Pending");
//        leaveRequest.setDuration(duration + " Days");
//
//        if (attachment != null && !attachment.isEmpty()) {
//            leaveRequest.setAttachment(attachment.getBytes());
//        }
//
//        leaveRequestRepository.save(leaveRequest);
//
//        // Deduct leave balance after successful request
//        deductLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);
//
//        // AUDIT
//        try {
//            CurrentUser currentUser = CurrentUser.getCurrentUser();
//            AuditRequest audit = AuditRequest.builder()
//                    .user(employeeId)
//                    .role(currentUser.getRole())
//                    .level("CREATE")
//                    .action("APPLY_LEAVE")
//                    .module("LEAVE")
//                    .entity("LeaveRequest")
//                    .entityId(String.valueOf(leaveRequest.getLeaveId()))
//                    .message(truncate("Leave request applied successfully", MESSAGE_MAX_LENGTH))
//                    .details(truncate(leaveRequestDTO.toString(), DETAILS_MAX_LENGTH))
//                    .serviceName("LEAVE-SERVICE")
//                    .build();
//
//            auditFeignClient.logAudit(audit);
//        } catch (Exception e) {
//            log.warn("Audit logging failed for applyForLeave: {}", e.getMessage());
//        }
//
//        return "Your Leave Request Sent Successfully";
//    }
//
//    // ================== FETCH USER LEAVE REQUESTS ==================
//    public List<LeaveResponseDTO> getLeaveRequestsForUser(
//            CurrentUser currentUser,
//            String status
//    ) {
//
//        String employeeId = currentUser.getEmployeeId();
//
//        List<LeaveRequest> leaveRequests =
//                (status != null && !status.isEmpty())
//                        ? leaveRequestRepository
//                                .findByEmployeeIdAndStatusIgnoreCase(employeeId, status)
//                        : leaveRequestRepository.findByEmployeeId(employeeId);
//
//        // AUDIT
//        try {
//            AuditRequest audit = AuditRequest.builder()
//                    .user(employeeId)
//                    .role(currentUser.getRole())
//                    .level("READ")
//                    .action("FETCH_LEAVE_REQUESTS")
//                    .module("LEAVE")
//                    .entity("LeaveRequest")
//                    .entityId("ALL")
//                    .message(truncate("Fetched leave requests", MESSAGE_MAX_LENGTH))
//                    .details(truncate("Status filter: " + status, DETAILS_MAX_LENGTH))
//                    .serviceName("LEAVE-SERVICE")
//                    .build();
//
//            auditFeignClient.logAudit(audit);
//        } catch (Exception e) {
//            log.warn("Audit logging failed for getLeaveRequestsForUser: {}", e.getMessage());
//        }
//
//        return leaveRequests.stream()
//                .map(lr -> new LeaveResponseDTO(
//                        lr.getCategory(),
//                        lr.getReason(),
//                        lr.getDuration(),
//                        lr.getStartDate(),
//                        lr.getEndDate(),
//                        lr.getAppliedDate(),
//                        lr.getStatus()
//                ))
//                .collect(Collectors.toList());
//    }
//
//    // ================== UPDATE LEAVE STATUS ==================
//    public String updateLeaveStatus(Long leaveId, String status) {
//
//        LeaveRequest leaveRequest =
//                leaveRequestRepository.findById(leaveId).orElse(null);
//
//        if (leaveRequest == null) {
//            return "Leave request not found!";
//        }
//
//        leaveRequest.setStatus(status);
//        leaveRequestRepository.save(leaveRequest);
//
//        // AUDIT
//        try {
//            CurrentUser currentUser = CurrentUser.getCurrentUser();
//            AuditRequest audit = AuditRequest.builder()
//                    .user(currentUser.getEmployeeId())
//                    .role(currentUser.getRole())
//                    .level("UPDATE")
//                    .action("UPDATE_LEAVE_STATUS")
//                    .module("LEAVE")
//                    .entity("LeaveRequest")
//                    .entityId(String.valueOf(leaveId))
//                    .message(truncate(
//                            "Leave status updated to " + status,
//                            MESSAGE_MAX_LENGTH
//                    ))
//                    .details(truncate(
//                            "Updated leave request ID: " + leaveId,
//                            DETAILS_MAX_LENGTH
//                    ))
//                    .serviceName("LEAVE-SERVICE")
//                    .build();
//
//            auditFeignClient.logAudit(audit);
//        } catch (Exception e) {
//            log.warn("Audit logging failed for updateLeaveStatus: {}", e.getMessage());
//        }
//
//        return "Leave request status updated successfully!";
//    }
//
//    // ================== HELPER METHODS ==================
//    private String checkLeaveBalance(String employeeId, String leaveType, long duration) {
//
//        EmployeeLeaveBalance leaveBalance =
//                employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
//                        .orElseThrow(() ->
//                                new RuntimeException("Employee leave balance not found")
//                        );
//
//        if ("Sick Leave".equalsIgnoreCase(leaveType)) {
//            if (leaveBalance.getSickLeaveBalance() < duration) {
//                return "Insufficient Sick Leave balance";
//            }
//        } else {
//            if (leaveBalance.getCasualLeaveBalance() < duration) {
//                return "Insufficient Casual Leave balance";
//            }
//        }
//
//        return "Sufficient balance";
//    }
//
//    private void deductLeaveBalance(String employeeId, String leaveType, long duration) {
//
//        EmployeeLeaveBalance leaveBalance =
//                employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
//                        .orElseThrow(() ->
//                                new RuntimeException("Employee leave balance not found")
//                        );
//
//        if ("Casual Leave".equalsIgnoreCase(leaveType)) {
//            leaveBalance.setCasualLeaveBalance(
//                    leaveBalance.getCasualLeaveBalance() - (int) duration
//            );
//        } else if ("Sick Leave".equalsIgnoreCase(leaveType)) {
//            leaveBalance.setSickLeaveBalance(
//                    leaveBalance.getSickLeaveBalance() - (int) duration
//            );
//        }
//
//        employeeLeaveBalanceRepository.save(leaveBalance);
//    }
//
//    private String truncate(String input, int maxLength) {
//        if (input == null) return null;
//        return input.length() <= maxLength
//                ? input
//                : input.substring(0, maxLength);
//    }
//}
package com.thrikaal.service;
 
=======
package com.thrikaal.service;

>>>>>>> main
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;
<<<<<<< HEAD
 
=======

>>>>>>> main
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
<<<<<<< HEAD
 
import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.LeaveRequestDTO;
import com.thrikaal.dto.LeaveResponseDTO;
import com.thrikaal.entity.EmployeeLeaveBalance;
import com.thrikaal.entity.LeaveRequest;
import com.thrikaal.repo.EmployeeLeaveBalanceRepository;
import com.thrikaal.repo.LeaveRequestRepository;
 
import lombok.extern.slf4j.Slf4j;
 
@Service
@Slf4j
public class LeaveRequestService {
 
    private static final int MESSAGE_MAX_LENGTH = 255;
    private static final int DETAILS_MAX_LENGTH = 2000;
 
    @Autowired
    private LeaveRequestRepository leaveRequestRepository;
 
    @Autowired
    private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;
 
    @Autowired
    private AuditFeignClient auditFeignClient;
 
    // ================== APPLY FOR LEAVE ==================
    @Transactional
    public String applyForLeave(LeaveRequestDTO leaveRequestDTO, String employeeId, MultipartFile attachment)
            throws IOException {
 
        if (leaveRequestDTO == null) {
            throw new IllegalArgumentException("Leave request is required");
        }
 
        if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
 
        long duration = ChronoUnit.DAYS.between(leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate()) + 1;
 
        if (duration <= 0) {
            throw new IllegalArgumentException("End date must be after or equal to start date");
        }
 
        // Prevent overlapping leave requests
        boolean exists = leaveRequestRepository.existsByEmployeeIdAndDateOverlap(
                employeeId,
                leaveRequestDTO.getStartDate(),
                leaveRequestDTO.getEndDate()
        );
 
        if (exists) {
            throw new IllegalArgumentException("You already have a leave request overlapping with these dates");
        }
 
        // Check leave balance
        String balanceStatus = checkLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);
 
        if (!"Sufficient balance".equals(balanceStatus)) {
            return balanceStatus;
        }
 
        LeaveRequest leaveRequest = new LeaveRequest();
        leaveRequest.setEmployeeId(employeeId);
        leaveRequest.setCategory(leaveRequestDTO.getCategory());
        leaveRequest.setStartDate(leaveRequestDTO.getStartDate());
        leaveRequest.setEndDate(leaveRequestDTO.getEndDate());
        leaveRequest.setReason(leaveRequestDTO.getReason());
        leaveRequest.setAppliedDate(LocalDateTime.now());
        leaveRequest.setStatus("Pending");
        leaveRequest.setDuration(duration + " Days");
 
        if (attachment != null && !attachment.isEmpty()) {
            leaveRequest.setAttachment(attachment.getBytes());
        }
 
        leaveRequestRepository.save(leaveRequest);
 
        // Deduct leave balance after successful request
        deductLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);
 
        // AUDIT (non-blocking)
        try {
            CurrentUser currentUser = CurrentUser.getCurrentUser();
            AuditRequest audit = AuditRequest.builder()
                    .user(employeeId)
                    .role(currentUser.getRole())
                    .level("CREATE")
                    .action("APPLY_LEAVE")
                    .module("LEAVE")
                    .entity("LeaveRequest")
                    .entityId(String.valueOf(leaveRequest.getLeaveId()))
                    .message(truncate("Leave request applied successfully", MESSAGE_MAX_LENGTH))
                    .details(truncate(leaveRequestDTO.toString(), DETAILS_MAX_LENGTH))
                    .serviceName("LEAVE-SERVICE")
                    .build();
 
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for applyForLeave: {}", e.getMessage());
        }
 
        return "Your Leave Request Sent Successfully";
    }
 
    // ================== FETCH USER LEAVE REQUESTS ==================
    public List<LeaveResponseDTO> getLeaveRequestsForUser(CurrentUser currentUser, String status) {
 
        String employeeId = currentUser.getEmployeeId();
 
        List<LeaveRequest> leaveRequests = (status != null && !status.trim().isEmpty())
                ? leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status.trim())
                : leaveRequestRepository.findByEmployeeId(employeeId);
 
        // AUDIT
        try {
            AuditRequest audit = AuditRequest.builder()
                    .user(employeeId)
                    .role(currentUser.getRole())
                    .level("READ")
                    .action("FETCH_LEAVE_REQUESTS")
                    .module("LEAVE")
                    .entity("LeaveRequest")
                    .entityId("ALL")
                    .message(truncate("Fetched leave requests", MESSAGE_MAX_LENGTH))
                    .details(truncate("Status filter: " + status, DETAILS_MAX_LENGTH))
                    .serviceName("LEAVE-SERVICE")
                    .build();
 
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for getLeaveRequestsForUser: {}", e.getMessage());
        }
 
        return leaveRequests.stream()
                .map(lr -> new LeaveResponseDTO(
                        lr.getCategory(),
                        lr.getReason(),
                        lr.getDuration(),
                        lr.getStartDate(),
                        lr.getEndDate(),
                        lr.getAppliedDate(),
                        lr.getStatus()
                ))
                .collect(Collectors.toList());
    }
 
    // ================== UPDATE LEAVE STATUS ==================
    @Transactional
    public String updateLeaveStatus(Long leaveId, String status) {
 
        LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);
 
        if (leaveRequest == null) {
            return "Leave request not found!";
        }
 
        leaveRequest.setStatus(status);
        leaveRequestRepository.save(leaveRequest);
 
        // AUDIT
        try {
            CurrentUser currentUser = CurrentUser.getCurrentUser();
            AuditRequest audit = AuditRequest.builder()
                    .user(currentUser.getEmployeeId())
                    .role(currentUser.getRole())
                    .level("UPDATE")
                    .action("UPDATE_LEAVE_STATUS")
                    .module("LEAVE")
                    .entity("LeaveRequest")
                    .entityId(String.valueOf(leaveId))
                    .message(truncate("Leave status updated to " + status, MESSAGE_MAX_LENGTH))
                    .details(truncate("Updated leave request ID: " + leaveId, DETAILS_MAX_LENGTH))
                    .serviceName("LEAVE-SERVICE")
                    .build();
 
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for updateLeaveStatus: {}", e.getMessage());
        }
 
        return "Leave request status updated successfully!";
    }
 
    // ================== HELPER METHODS ==================
 
    /**
     * RULE (as you requested):
     * - If leaveType is "Sick Leave" -> use Sick balance
     * - Else -> use Casual balance
     */
    private String checkLeaveBalance(String employeeId, String leaveType, long duration) {
 
        EmployeeLeaveBalance leaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee leave balance not found"));
 
        boolean isSickLeave = isSickLeave(leaveType);
 
        if (isSickLeave) {
            if (leaveBalance.getSickLeaveBalance() < duration) {
                return "Insufficient Sick Leave balance";
            }
        } else {
            if (leaveBalance.getCasualLeaveBalance() < duration) {
                return "Insufficient Casual Leave balance";
            }
        }
 
        return "Sufficient balance";
    }
 
    /**
     * RULE (as you requested):
     * - If leaveType is "Sick Leave" -> deduct from Sick
     * - Else -> deduct from Casual
     */
    private void deductLeaveBalance(String employeeId, String leaveType, long duration) {
 
        EmployeeLeaveBalance leaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee leave balance not found"));
 
        boolean isSickLeave = isSickLeave(leaveType);
 
        // Debug: will show exactly what category is coming from UI/API
        log.info("Deducting balance: employeeId={}, leaveType='{}', isSickLeave={}, duration={}",
                employeeId, leaveType, isSickLeave, duration);
 
        if (isSickLeave) {
            leaveBalance.setSickLeaveBalance(leaveBalance.getSickLeaveBalance() - (int) duration);
        } else {
            leaveBalance.setCasualLeaveBalance(leaveBalance.getCasualLeaveBalance() - (int) duration);
        }
 
        employeeLeaveBalanceRepository.save(leaveBalance);
 
        log.info("Deduction done: employeeId={}, newCasual={}, newSick={}",
                employeeId, leaveBalance.getCasualLeaveBalance(), leaveBalance.getSickLeaveBalance());
    }
 
    /**
     * Central sick-detection helper:
     * - returns TRUE only when the category really represents Sick Leave
     * - everything else becomes Casual (as per your rule)
     *
     * Supports common values:
     *  "Sick Leave", "sick leave", "SICK_LEAVE", "SL", "sick"
     */
    private boolean isSickLeave(String leaveType) {
        if (leaveType == null) return false;
 
        String t = leaveType.trim().toLowerCase();
        t = t.replace("_", " ").replace("-", " ").trim(); // normalize separators
 
        return t.equals("sick leave") || t.equals("sick") || t.equals("sl") || t.equals("sickleave");
    }
 
    private String truncate(String input, int maxLength) {
        if (input == null) return null;
        return input.length() <= maxLength ? input : input.substring(0, maxLength);
    }
=======

import com.thrikaal.client.*;
import com.thrikaal.dto.*;
import com.thrikaal.exception.*;

import com.thrikaal.SecurityConfig.CurrentUser;

import com.thrikaal.entity.EmployeeLeaveBalance;
import com.thrikaal.entity.LeaveRequest;

import com.thrikaal.repo.EmployeeLeaveBalanceRepository;
import com.thrikaal.repo.LeaveRequestRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Service responsible for handling employee leave requests.
 *
 * Covers: - Applying for leave - Validating leave balance and overlap rules -
 * Fetching leave history for users - Admin actions (approve / reject) - Audit
 * logging for all major operations
 */
@Service
@Slf4j
public class LeaveRequestService {

	/** Max lengths to safely store audit messages */
	private static final int MESSAGE_MAX_LENGTH = 255;
	private static final int DETAILS_MAX_LENGTH = 2000;

	@Autowired
	private NotificationClient notificationClient;

	/** Repository for leave request persistence */
	@Autowired
	private LeaveRequestRepository leaveRequestRepository;

	/** Repository for employee leave balance updates */
	@Autowired
	private EmployeeLeaveBalanceRepository employeeLeaveBalanceRepository;

	/** Feign client for centralized audit logging */
	@Autowired
	private AuditFeignClient auditFeignClient;

	@Autowired
	private UserServiceClient userServiceClient;

	/**
	 * Applies for leave on behalf of an employee.
	 *
	 * Validations performed: - Request and dates must be present - End date must
	 * not be before start date - Leave dates must not overlap with existing leaves
	 * - Employee must have sufficient leave balance
	 *
	 * On success: - Leave request is saved - Leave balance is deducted - Audit
	 * entry is recorded
	 */
	@Transactional
	public String applyForLeave(LeaveRequestDTO leaveRequestDTO, String employeeId, MultipartFile attachment)
			throws IOException {

		if (leaveRequestDTO == null) {
			throw new LeaveRequestNotFoundException("Leave request is required");
		}

		if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
			throw new LeaveDatesNotFoundException("Start date and end date are required");
		}

		/** Calculate leave duration (inclusive of start and end date) */
		long duration = ChronoUnit.DAYS.between(leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate()) + 1;

		if (duration <= 0) {
			throw new LeaveEndDateException("End date must be after or equal to start date");
		}

		/** Prevent overlapping leave requests for the same employee */
		boolean exists = leaveRequestRepository.existsByEmployeeIdAndDateOverlap(employeeId,
				leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate());

		if (exists) {
			throw new LeaveDatesOverlapedException("You already have a leave request overlapping with these dates");
		}

		/** Check if employee has sufficient leave balance */
		String balanceStatus = checkLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);

		if (!"Sufficient balance".equals(balanceStatus)) {
			throw new InsufficientLeaveBalanceException(balanceStatus);
		}

		/** Build and persist leave request entity */
		LeaveRequest leaveRequest = new LeaveRequest();
		leaveRequest.setEmployeeId(employeeId);
		leaveRequest.setCategory(leaveRequestDTO.getCategory());
		leaveRequest.setStartDate(leaveRequestDTO.getStartDate());
		leaveRequest.setEndDate(leaveRequestDTO.getEndDate());
		leaveRequest.setReason(leaveRequestDTO.getReason());
		leaveRequest.setAppliedDate(LocalDateTime.now());
		leaveRequest.setStatus("Pending");
		leaveRequest.setDuration(duration + " Days");

		/** Store attachment only if provided */
		if (attachment != null && !attachment.isEmpty()) {
			leaveRequest.setAttachment(attachment.getBytes());
		}

		leaveRequestRepository.save(leaveRequest);

		/** Deduct leave balance after successful submission */
		deductLeaveBalance(employeeId, leaveRequestDTO.getCategory(), duration);

		/** Audit logging (non-blocking) */
		try {
			CurrentUser currentUser = CurrentUser.getCurrentUser();
			AuditRequest audit = AuditRequest.builder().user(employeeId).role(currentUser.getRole()).level("CREATE")
					.action("APPLY_LEAVE").module("LEAVE").entity("LeaveRequest")
					.entityId(String.valueOf(leaveRequest.getLeaveId()))
					.message(truncate("Leave request applied successfully", MESSAGE_MAX_LENGTH))
					.details(truncate(leaveRequestDTO.toString(), DETAILS_MAX_LENGTH)).serviceName("LEAVE-SERVICE")
					.build();

			auditFeignClient.logAudit(audit);
		} catch (Exception e) {
			/** Audit failures should never block business flow */
			log.warn("Audit logging failed for applyForLeave: {}", e.getMessage());
		}

		List<EmployeeDTO> admins = userServiceClient.getEmployeesByRole("ADMIN");

		if (admins == null || admins.isEmpty()) {
			throw new IllegalStateException("No ADMIN found to assign ticket");
		}

		// pick first admin (simple). Later you can do round-robin/least-loaded.
		String adminEmployeeId = admins.get(0).getEmployeeId();

		// assign ticket
		leaveRequest.setAdminId(adminEmployeeId);

		NotificationDto dto = new NotificationDto();

		dto.setEmployeeId(adminEmployeeId);
		dto.setMessage(leaveRequestDTO.getReason());
		dto.setTitle("Leave Applied For: " + leaveRequestDTO.getCategory());
		dto.setCreatedBy(leaveRequestDTO.getEmployeeId());

		notificationClient.createNotificationForServices(dto);
		return "Your Leave Request Sent Successfully";
	}

	/**
	 * Fetches leave requests for the currently logged-in user.
	 *
	 * Supports optional filtering by status (e.g., Pending, Approved).
	 */
	public List<LeaveResponseDTO> getLeaveRequestsForUser(CurrentUser currentUser, String status) {

		String employeeId = currentUser.getEmployeeId();

		List<LeaveRequest> leaveRequests = (status != null && !status.trim().isEmpty())
				? leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status.trim())
				: leaveRequestRepository.findByEmployeeId(employeeId);

		/** Audit read operation */
		try {
			AuditRequest audit = AuditRequest.builder().user(employeeId).role(currentUser.getRole()).level("READ")
					.action("FETCH_LEAVE_REQUESTS").module("LEAVE").entity("LeaveRequest").entityId("ALL")
					.message(truncate("Fetched leave requests", MESSAGE_MAX_LENGTH))
					.details(truncate("Status filter: " + status, DETAILS_MAX_LENGTH)).serviceName("LEAVE-SERVICE")
					.build();

			auditFeignClient.logAudit(audit);
		} catch (Exception e) {
			log.warn("Audit logging failed for getLeaveRequestsForUser: {}", e.getMessage());
		}

		/** Convert entity list to response DTOs */
		return leaveRequests
				.stream().map(lr -> new LeaveResponseDTO(lr.getCategory(), lr.getReason(), lr.getDuration(),
						lr.getStartDate(), lr.getEndDate(), lr.getAppliedDate(), lr.getStatus()))
				.collect(Collectors.toList());
	}

	/**
	 * Updates leave status from admin panel.
	 *
	 * If leave is rejected, previously deducted leave balance is restored to the
	 * employee.
	 */
	@Transactional
	public String updateLeaveStatus(Long leaveId, String status) {
		LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);

		if (leaveRequest == null) {
			throw new LeaveRequestNotFoundException("Leave request not found!");
		}

		/** Restore leave balance if rejected */
		if ("REJECTED".equalsIgnoreCase(status)) {
			restoreLeaveBalance(leaveRequest.getEmployeeId(), leaveRequest.getCategory(), leaveRequest.getDuration());
		}
		/** deduct leaves */
		if ("PENDING".equalsIgnoreCase(status)) {
			String duration = leaveRequest.getDuration();
			int leaveDuration = Integer.parseInt(duration.replaceAll("[^0-9]", ""));
			deductLeaveBalance(leaveRequest.getEmployeeId(), leaveRequest.getCategory(), leaveDuration);
		}

		leaveRequest.setStatus(status);
		leaveRequestRepository.save(leaveRequest);

		/** Audit admin update */
		try {
			CurrentUser currentUser = CurrentUser.getCurrentUser();
			AuditRequest audit = AuditRequest.builder().user(currentUser.getEmployeeId()).role(currentUser.getRole())
					.level("UPDATE").action("UPDATE_LEAVE_STATUS").module("LEAVE").entity("LeaveRequest")
					.entityId(String.valueOf(leaveId))
					.message(truncate("Leave status updated to " + status, MESSAGE_MAX_LENGTH))
					.details(truncate("Updated leave request ID: " + leaveId, DETAILS_MAX_LENGTH))
					.serviceName("LEAVE-SERVICE").build();

			auditFeignClient.logAudit(audit);
		} catch (Exception e) {
			log.warn("Audit logging failed for updateLeaveStatus: {}", e.getMessage());
		}

		List<EmployeeDTO> admins = userServiceClient.getEmployeesByRole("ADMIN");

		if (admins == null || admins.isEmpty()) {
			throw new IllegalStateException("No ADMIN found to assign ticket");
		}

		// pick first admin (simple). Later you can do round-robin/least-loaded.
		String adminEmployeeId = admins.get(0).getEmployeeId();

		// assign ticket
		leaveRequest.setAdminId(adminEmployeeId);

		NotificationDto dto = new NotificationDto();

		dto.setEmployeeId(leaveRequest.getEmployeeId());
		dto.setMessage(leaveRequest.getReason());
		dto.setTitle("Leave Status Updated: " + leaveRequest.getStatus() + " For: " + leaveRequest.getCategory());
		dto.setCreatedBy(adminEmployeeId);

		notificationClient.createNotificationForServices(dto);

		return "Leave request status updated successfully!";
	}

	/**
	 * Restores leave balance when a leave request is rejected.
	 *
	 * Parses numeric days from stored duration string and credits the appropriate
	 * leave type.
	 */
	private void restoreLeaveBalance(String employeeId, String leaveCategory, String duration) {

		int leaveDuration = Integer.parseInt(duration.replaceAll("[^0-9]", ""));

		EmployeeLeaveBalance leaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Employee leave balance not found"));

		if ("Sick Leave".equalsIgnoreCase(leaveCategory)) {
			leaveBalance.setSickLeaveBalance(leaveBalance.getSickLeaveBalance() + leaveDuration);
		} else {
			leaveBalance.setCasualLeaveBalance(leaveBalance.getCasualLeaveBalance() + leaveDuration);
		}

		employeeLeaveBalanceRepository.save(leaveBalance);
	}

	// ================== HELPER METHODS ==================

	/**
	 * Checks if employee has enough leave balance.
	 *
	 * Rule: - Sick Leave → use sick balance - All other categories → use casual
	 * balance
	 */
	private String checkLeaveBalance(String employeeId, String leaveType, long duration) {

		EmployeeLeaveBalance leaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Employee leave balance not found"));

		boolean isSickLeave = isSickLeave(leaveType);

		if (isSickLeave && leaveBalance.getSickLeaveBalance() < duration) {
			return "Insufficient Sick Leave balance";
		}

		if (!isSickLeave && leaveBalance.getCasualLeaveBalance() < duration) {
			return "Insufficient Casual Leave balance";
		}

		return "Sufficient balance";
	}

	/**
	 * Deducts leave balance after successful leave request submission.
	 */
	private void deductLeaveBalance(String employeeId, String leaveType, long duration) {

		EmployeeLeaveBalance leaveBalance = employeeLeaveBalanceRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Employee leave balance not found"));

		boolean isSickLeave = isSickLeave(leaveType);

		/** Useful for production debugging */
		log.info("Deducting balance: employeeId={}, leaveType='{}', isSickLeave={}, duration={}", employeeId, leaveType,
				isSickLeave, duration);

		if (isSickLeave) {
			leaveBalance.setSickLeaveBalance(leaveBalance.getSickLeaveBalance() - (int) duration);
		} else {
			leaveBalance.setCasualLeaveBalance(leaveBalance.getCasualLeaveBalance() - (int) duration);
		}

		employeeLeaveBalanceRepository.save(leaveBalance);

		log.info("Deduction done: employeeId={}, newCasual={}, newSick={}", employeeId,
				leaveBalance.getCasualLeaveBalance(), leaveBalance.getSickLeaveBalance());
	}

	/**
	 * Centralized helper to detect sick leave category.
	 *
	 * Supports multiple formats from UI/API: "Sick Leave", "sick", "SL",
	 * "SICK_LEAVE"
	 */
	private boolean isSickLeave(String leaveType) {
		if (leaveType == null)
			return false;

		String t = leaveType.trim().toLowerCase().replace("_", " ").replace("-", " ");

		return t.equals("sick leave") || t.equals("sick") || t.equals("sl") || t.equals("sickleave");
	}

	/**
	 * Safely truncates strings for audit storage.
	 */
	private String truncate(String input, int maxLength) {
		if (input == null)
			return null;
		return input.length() <= maxLength ? input : input.substring(0, maxLength);
	}

	/**
	 * Delete a LeaveRequest by its ID
	 *
	 * @param leaveId the ID of the leave request to delete
	 * @return a success or failure message
	 */
	@Transactional
	public String deleteLeaveRequest(Long leaveId) {

		LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);

		if (leaveRequest == null) {
			throw new LeaveRequestNotFoundException("Leave request not found!");
		}

		// Check if the LeaveRequest exists before deleting
		if (!leaveRequestRepository.existsById(leaveId)) {
			throw new LeaveRequestNotFoundException("Leave Request not found!");
		}

		// Delete the LeaveRequest
		leaveRequestRepository.deleteByLeaveId(leaveId);

		List<EmployeeDTO> admins = userServiceClient.getEmployeesByRole("ADMIN");

		if (admins == null || admins.isEmpty()) {
			throw new IllegalStateException("No ADMIN found to assign ticket");
		}

		// pick first admin (simple). Later you can do round-robin/least-loaded.
		String adminEmployeeId = admins.get(0).getEmployeeId();

		// assign ticket
		leaveRequest.setAdminId(adminEmployeeId);

		NotificationDto dto = new NotificationDto();

		dto.setEmployeeId(leaveRequest.getEmployeeId());
		dto.setMessage(leaveRequest.getReason());
		dto.setTitle("Leave Status Updated: " + leaveRequest.getStatus() + " For: " + leaveRequest.getCategory());
		dto.setCreatedBy(adminEmployeeId);
		notificationClient.createNotificationForServices(dto);

		return "Leave Request deleted successfully!";
	}
>>>>>>> main
}
 
 