package com.thrikaal.service;

import com.thrikaal.SecurityConfig.CurrentUser;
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

	@Autowired
	private LeaveRequestRepository leaveRequestRepository;

	public String applyForLeave(LeaveRequestDTO leaveRequestDTO, String employeeId, MultipartFile attachment)
	        throws IOException {

	    if (leaveRequestDTO.getStartDate() == null || leaveRequestDTO.getEndDate() == null) {
	        throw new IllegalArgumentException("Start date and end date are required");
	    }

	    long duration = ChronoUnit.DAYS.between(leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate()) + 1;
	    if (duration <= 0) {
	        throw new IllegalArgumentException("End date must be after or equal to start date");
	    }

	    // Check for duplicate/overlapping leave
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
	    return "Your Leave Request Sent Successfully";
	}


	// Get leave requests for current user with optional status filter
	public List<LeaveResponseDTO> getLeaveRequestsForUser(CurrentUser currentUser, String status) {
		List<LeaveRequest> leaveRequests;

		String employeeId = currentUser.getEmployeeId();
		System.out.println("Employee ID: " + employeeId);
		System.out.println("Status Filter: " + status);
		System.out.print(currentUser.getEmail());
		log.info("Fetching leave requests for employeeId: {} with status filter: {}", employeeId, status);

		if (status != null && !status.isEmpty()) {
			leaveRequests = leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status);
		} else {
			leaveRequests = leaveRequestRepository.findByEmployeeId(employeeId);
		}

		return leaveRequests
				.stream().map(lr -> new LeaveResponseDTO(lr.getCategory(), lr.getReason(), lr.getDuration(),
						lr.getStartDate(), lr.getEndDate(), lr.getAppliedDate(), lr.getStatus()))
				.collect(Collectors.toList());
	}

	// Method to get leave requests by employeeId and optional status filter
//    public List<LeaveResponseDTO> getLeaveRequestsByEmployeeId(String employeeId, String status) {
//        List<LeaveRequest> leaveRequests;
//
//        if (status != null && !status.isEmpty()) {
//            // Filter by employeeId and status
//            leaveRequests = leaveRequestRepository.findByEmployeeIdAndStatusIgnoreCase(employeeId, status);
//        } else {
//            // No status filter, return all leave requests for the employee
//            leaveRequests = leaveRequestRepository.findByEmployeeId(employeeId);
//        }
//
//        // Convert LeaveRequest entities to LeaveResponseDTOs
//        return leaveRequests.stream().map(leaveRequest -> new LeaveResponseDTO(
//                leaveRequest.getCategory(),
//                leaveRequest.getReason(),
//                String.valueOf(leaveRequest.getDuration()),
//                leaveRequest.getStartDate(),
//                leaveRequest.getEndDate(),
//                leaveRequest.getAppliedDate(),
//                leaveRequest.getStatus()
//        )).collect(Collectors.toList());
//    }
//    
//    
	// Method to update the status of a leave request
	public String updateLeaveStatus(Long leaveId, String status) {
		// Find the leave request by its ID
		LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveId).orElse(null);

		if (leaveRequest == null) {
			return "Leave request not found!";
		}

		// Set the new status
		leaveRequest.setStatus(status);

		// Save the updated leave request back to the database
		leaveRequestRepository.save(leaveRequest);

		return "Leave request status updated successfully!";
	}
}
