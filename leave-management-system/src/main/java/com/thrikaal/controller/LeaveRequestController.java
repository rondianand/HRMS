package com.thrikaal.controller;

import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.dto.LeaveRequestDTO;
import com.thrikaal.dto.LeaveResponseDTO;
import com.thrikaal.service.LeaveRequestService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/leave-requests")
public class LeaveRequestController {

	@Autowired
	private LeaveRequestService leaveRequestService;

	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	@PostMapping("/apply")
	public ResponseEntity<?> applyForLeave(@RequestPart("leaveRequestDTO") LeaveRequestDTO leaveRequestDTO,
			@RequestPart(value = "attachment", required = false) MultipartFile attachment) {
		try {
			String employeeId = currentUser().getEmployeeId(); // get employeeId from token
			String message = leaveRequestService.applyForLeave(leaveRequestDTO, employeeId, attachment);
			return ResponseEntity.ok(Map.of("message", message));
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
		}
	}

	@GetMapping("/my-leaves")
	public ResponseEntity<List<LeaveResponseDTO>> getMyLeaves(@RequestParam(required = false) String status) {
		List<LeaveResponseDTO> leaveRequests = leaveRequestService.getLeaveRequestsForUser(currentUser(), status);
		return ResponseEntity.ok(leaveRequests);
	}

	// Endpoint to update the status of a leave request
	@PutMapping("/update-status/{leaveId}")
	public ResponseEntity<String> updateLeaveStatus(@PathVariable Long leaveId, // Leave ID to identify the request
			@RequestParam String status) { // New status (e.g., Pending, Approved, Rejected)

		String responseMessage = leaveRequestService.updateLeaveStatus(leaveId, status);

		return ResponseEntity.ok(responseMessage); // Return success message
	}
}
