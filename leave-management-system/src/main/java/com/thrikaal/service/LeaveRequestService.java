////package com.thrikaal.service;
////
////import com.thrikaal.SecurityConfig.CurrentUser;
////import com.thrikaal.dto.LeaveRequestDTO;
////import com.thrikaal.dto.LeaveResponseDTO;
////import com.thrikaal.entity.LeaveRequest;
////import com.thrikaal.repo.LeaveRequestRepository;
////
////import lombok.extern.slf4j.Slf4j;
////
////import org.springframework.beans.factory.annotation.Autowired;
////import org.springframework.stereotype.Service;
////import org.springframework.web.multipart.MultipartFile;
////
////import java.io.IOException;
////import java.time.LocalDateTime;
////import java.time.temporal.ChronoUnit;
////import java.util.List;
////import java.util.stream.Collectors;
////
////@Service
////@Slf4j
////public class LeaveRequestService {
////
////	@Autowired
////	private LeaveRequestRepository leaveRequestRepository;
////
////	public String applyForLeave(LeaveRequestDTO leaveRequestDTO, String employeeId, MultipartFile attachment)
////	        throws IOException {
////
////	    if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
////	        throw new IllegalArgumentException("Start date and end date are required");
////	    }
////
////	    long duration = ChronoUnit.DAYS.between(leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate()) + 1;
////	    if (duration <= 0) {
////	        throw new IllegalArgumentException("End date must be after or equal to start date");
////	    }
////
////	    // Check for duplicate/overlapping leave
////	    boolean exists = leaveRequestRepository.existsByEmployeeIdAndDateOverlap(
////	            employeeId,
////	            leaveRequestDTO.getStartDate(),
////	            leaveRequestDTO.getEndDate()
////	    );
////
////	    if (exists) {
////	        throw new IllegalArgumentException("You already have a leave request overlapping with these dates");
////	    }
////
////	    LeaveRequest leaveRequest = new LeaveRequest();
////	    leaveRequest.setEmployeeId(employeeId);
////	    leaveRequest.setCategory(leaveRequestDTO.getCategory());
////	    leaveRequest.setStartDate(leaveRequestDTO.getStartDate());
////	    leaveRequest.setEndDate(leaveRequestDTO.getEndDate());
////	    leaveRequest.setReason(leaveRequestDTO.getReason());
////	    leaveRequest.setAppliedDate(LocalDateTime.now());
////	    leaveRequest.setStatus("Pending");
////	    leaveRequest.setDuration(duration + " Days");
////
////	    if (attachment != null && !attachment.isEmpty()) {
////	        leaveRequest.setAttachment(attachment.getBytes());
////	    }
////
////	    leaveRequestRepository.save(leaveRequest);
////	    return "Your Leave Request Sent Successfully";
////	}
////
////
////	// Get leave requests for current user with optional status filter
////	public List<LeaveResponseDTO> getLeaveRequestsForUser(CurrentUser currentUser, String status) {
////		List<LeaveRequest> leaveRequests;
////
////		String employeeId = currentUser.getEmployeeId();
////		System.out.println("Employee ID: " + employeeId);
////		System.out.println("Status Filter: " + status);
////		System.out.print(currentUser.getEmail());
////		log.info("Fetching leave requests for employeeId: {} with status filter: {}", employeeId, status);
////
////		if (status != null && !status.isEmpty()) {
////			leaveRequests = leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status);
////		} else {
////			leaveRequests = leaveRequestRepository.findByEmployeeId(employeeId);
////		}
////
////		return leaveRequests
////				.stream().map(lr -> new LeaveResponseDTO(lr.getCategory(), lr.getReason(), lr.getDuration(),
////						lr.getStartDate(), lr.getEndDate(), lr.getAppliedDate(), lr.getStatus()))
////				.collect(Collectors.toList());
////	}
////
////	// Method to get leave requests by employeeId and optional status filter
//////    public List<LeaveResponseDTO> getLeaveRequestsByEmployeeId(String employeeId, String status) {
//////        List<LeaveRequest> leaveRequests;
//////
//////        if (status != null && !status.isEmpty()) {
//////            // Filter by employeeId and status
//////            leaveRequests = leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status);
//////        } else {
//////            // No status filter, return all leave requests for the employee
//////            leaveRequests = leaveRequestRepository.findByEmployeeId(employeeId);
//////        }
//////
//////        // Convert LeaveRequest entities to LeaveResponseDTOs
//////        return leaveRequests.stream().map(leaveRequest -> new LeaveResponseDTO(
//////                leaveRequest.getCategory(),
//////                leaveRequest.getReason(),
//////                String.valueOf(leaveRequest.getDuration()),
//////                leaveRequest.getStartDate(),
//////                leaveRequest.getEndDate(),
//////                leaveRequest.getAppliedDate(),
//////                leaveRequest.getStatus()
//////        )).collect(Collectors.toList());
//////    }
//////    
//////    
////	// Method to update the status of a leave request
////	public String updateLeaveStatus(Long leaveId, String status) {
////		// Find the leave request by its ID
////		LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);
////
////		if (leaveRequest == null) {
////			return "Leave request not found!";
////		}
////
////		// Set the new status
////		leaveRequest.setStatus(status);
////
////		// Save the updated leave request back to the database
////		leaveRequestRepository.save(leaveRequest);
////
////		return "Leave request status updated successfully!";
////	}
////}
//
//
package com.thrikaal.service;

import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.LeaveRequestDTO;
import com.thrikaal.dto.LeaveResponseDTO;
import com.thrikaal.entity.LeaveRequest;
import com.thrikaal.repo.LeaveRequestRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class LeaveRequestService {

    private static final int MESSAGE_MAX_LENGTH = 255;
    private static final int DETAILS_MAX_LENGTH = 2000;

    @Autowired
    private LeaveRequestRepository leaveRequestRepository;

    @Autowired
    private AuditFeignClient auditFeignClient;

    public String applyForLeave(LeaveRequestDTO leaveRequestDTO, String employeeId, MultipartFile attachment)
            throws IOException {

        if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }

        long duration = ChronoUnit.DAYS.between(leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate()) + 1;
        if (duration <= 0) {
            throw new IllegalArgumentException("End date must be after or equal to start date");
        }

        boolean exists = leaveRequestRepository.existsByEmployeeIdAndDateOverlap(
                employeeId,
                leaveRequestDTO.getStartDate(),
                leaveRequestDTO.getEndDate()
        );

        if (exists) {
            throw new IllegalArgumentException("You already have a leave request overlapping with these dates");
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

        // Audit
        try {
            CurrentUser currentUser = CurrentUser.getCurrentUser();
            AuditRequest audit = AuditRequest.builder()
                    .user(employeeId)
                    .role(currentUser.getRole())
                    .level("CREATE")
                    .action("APPLY_LEAVE")
                    .module("LEAVE")
                    .entity("LeaveRequest")
                    .message(truncate("Leave request applied successfully", MESSAGE_MAX_LENGTH))
                    .serviceName("LEAVE-SERVICE")
                    .details(truncate(leaveRequestDTO.toString(), DETAILS_MAX_LENGTH))
                    .build();
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for applyForLeave: {}", e.getMessage());
        }

        return "Your Leave Request Sent Successfully";
    }

    public List<LeaveResponseDTO> getLeaveRequestsForUser(CurrentUser currentUser, String status) {
        List<LeaveRequest> leaveRequests;
        String employeeId = currentUser.getEmployeeId();

        if (status != null && !status.isEmpty()) {
            leaveRequests = leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status);
        } else {
            leaveRequests = leaveRequestRepository.findByEmployeeId(employeeId);
        }

        // Audit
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
                    .serviceName("LEAVE-SERVICE")
                    .details(truncate("Status filter: " + status, DETAILS_MAX_LENGTH))
                    .build();
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for getLeaveRequestsForUser: {}", e.getMessage());
        }

        return leaveRequests
                .stream().map(lr -> new LeaveResponseDTO(lr.getCategory(), lr.getReason(), lr.getDuration(),
                        lr.getStartDate(), lr.getEndDate(), lr.getAppliedDate(), lr.getStatus()))
                .collect(Collectors.toList());
    }

    public String updateLeaveStatus(Long leaveId, String status) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);

        if (leaveRequest == null) {
            return "Leave request not found!";
        }

        leaveRequest.setStatus(status);
        leaveRequestRepository.save(leaveRequest);

        // Audit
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
                    .serviceName("LEAVE-SERVICE")
                    .details(truncate("Updated leave request ID: " + leaveId, DETAILS_MAX_LENGTH))
                    .build();
            auditFeignClient.logAudit(audit);
        } catch (Exception e) {
            log.warn("Audit logging failed for updateLeaveStatus: {}", e.getMessage());
        }

        return "Leave request status updated successfully!";
    }

    private String truncate(String input, int maxLength) {
        if (input == null) return null;
        return input.length() <= maxLength ? input : input.substring(0, maxLength);
    }
}
