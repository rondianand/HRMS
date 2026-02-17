package com.thrikaal.controller;

import com.thrikaal.SecurityConfig.CurrentUser;
import java.util.List;
import java.util.Map;

import com.thrikaal.dto.EmployeeLeaveDTO;
import com.thrikaal.dto.LeaveBalanceDTO;
import com.thrikaal.dto.LeaveRequestDTO;
import com.thrikaal.dto.LeaveResponseDTO;

import com.thrikaal.service.LeaveAdminService;
import com.thrikaal.service.LeaveBalanceService;
import com.thrikaal.service.LeaveRequestService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * REST controller responsible for handling all leave-related operations: -
 * Applying for leave - Viewing leave requests - Approving / rejecting leaves
 * (admin) - Generating and viewing leave balances
 */
@RestController
@RequestMapping("/leave-requests")
public class LeaveRequestController {

	@Autowired
	private LeaveRequestService leaveRequestService;

	@Autowired
	private LeaveBalanceService leaveBalanceService;

	@Autowired
	private LeaveAdminService leaveAdminService;

	/**
	 * Retrieves the currently authenticated user from the security context.
	 *
	 * @return authenticated CurrentUser
	 * @throws RuntimeException if the user is not authenticated
	 */
	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	/**
	 * Applies for a leave on behalf of the currently logged-in employee. Supports
	 * optional file attachment (e.g., medical documents).
	 *
	 * @param leaveRequestDTO leave details submitted by the employee
	 * @param attachment      optional supporting document
	 * @return success or error response
	 */
	@PostMapping("/apply")
	public ResponseEntity<?> applyForLeave(@RequestPart("leaveRequestDTO") LeaveRequestDTO leaveRequestDTO,
			@RequestPart(value = "attachment", required = false) MultipartFile attachment) {

		try {
			String employeeId = currentUser().getEmployeeId();
			String message = leaveRequestService.applyForLeave(leaveRequestDTO, employeeId, attachment);
			return ResponseEntity.ok(Map.of("message", message));
		} catch (Exception e) {
			e.printStackTrace();
			return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
		}
	}

	/**
	 * Fetches leave requests of the current user. Optionally filters by leave
	 * status (PENDING, APPROVED, REJECTED).
	 *
	 * @param status optional leave status filter
	 * @return list of leave requests
	 */
	@GetMapping("/my-leaves")
	public ResponseEntity<List<LeaveResponseDTO>> getMyLeaves(@RequestParam(required = false) String status) {

		List<LeaveResponseDTO> leaveRequests = leaveRequestService.getLeaveRequestsForUser(currentUser(), status);
		return ResponseEntity.ok(leaveRequests);
	}

	/**
	 * Updates the status of a leave request. Intended to be used from the admin
	 * panel.
	 *
	 * @param leaveId unique identifier of the leave request
	 * @param status  new status (APPROVED or REJECTED)
	 * @return confirmation message
	 */
	@PutMapping("/update-status/{leaveId}")
	public ResponseEntity<String> updateLeaveStatus(@PathVariable Long leaveId, @RequestParam String status) {

		String responseMessage = leaveRequestService.updateLeaveStatus(leaveId, status);
		return ResponseEntity.ok(responseMessage);
	}

	/**
	 * Manually triggers leave balance generation for all employees. This endpoint
	 * is intended for development or administrative use only.
	 *
	 * @return operation result message
	 */
	@PostMapping("/generate-balance")
	public String generateLeaveBalance() {
		try {
			leaveBalanceService.generateLeaveBalanceForAllEmployees();
			return "Leave balance generated successfully!";
		} catch (Exception e) {
			return "Error generating leave balance: " + e.getMessage();
		}
	}

	/**
	 * Retrieves leave balances for all employees. Typically used for administrative
	 * reporting.
	 *
	 * @return list of leave balances
	 */
	@GetMapping("/leave-balance")
	public List<LeaveBalanceDTO> getAllLeaveBalances() {
		return leaveBalanceService.getAllLeaveBalances();
	}

	/**
	 * Retrieves all pending leave requests. Used by administrators to review and
	 * take action.
	 *
	 * @return list of pending employee leave details
	 */
	@GetMapping("/pending")
	public List<EmployeeLeaveDTO> getPendingLeaves() {
		List<EmployeeLeaveDTO> pendingLeaves = leaveAdminService.getPendingEmployeeLeaveDetails();
		return pendingLeaves;
	}
	
	 /**
     * Endpoint to get all non-pending leave requests for all employees.
     *
     * @return List of non-pending leave requests with employee details.
     */
    @GetMapping("/non-pending")
    public List<EmployeeLeaveDTO> getNonPendingLeaves() {
    	List<EmployeeLeaveDTO> nonPendingLeaves = leaveAdminService.getNonPendingEmployeeLeaveDetails();
    	return nonPendingLeaves;
    }
    
    /**
     * DELETE /api/leave-requests/{leaveId}
     * Delete a leave request by its ID
     */
    @DeleteMapping("/delete/{leaveId}")
    public ResponseEntity<String> deleteLeaveRequest(@PathVariable Long leaveId) {
        String response = leaveRequestService.deleteLeaveRequest(leaveId);
        if (response.equals("Leave Request not found!")) {
            return ResponseEntity.status(404).body(response);
        }
        return ResponseEntity.ok(response);
    }
}
