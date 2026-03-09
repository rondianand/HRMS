package com.examployee_hub.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import com.examployee_hub.DTO.*;
import com.examployee_hub.entity.TerminationRequest;
import com.examployee_hub.feignclients.*;
import com.examployee_hub.repo.TerminationRequestRepository;
import com.examployee_hub.securityconfig.CurrentUser;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class EmployeeHubService {
	private final LeaveBalanceClient leaveServiceClient;

	private final UserClient userClient;

	private final AuditFeignClient auditFeignClient;

	private final TerminationRequestRepository terminationRequestRepository;

	private final NotificationClient notificationClient;

	public List<EmployeeHubResponse> getEmployeesForAdmin() {

		/** 1) Fetch attendance info from user_Service */
		List<UserResponse> use = userClient.getAdminEmployeees();

		/** 2️) Fetch leave balances from leave-service */
		List<LeaveBalanceDTO> leaveBalances = leaveServiceClient.getAllLeaveBalances();

		/** 3️) Map leave balances by employeeId */
		Map<String, Integer> leaveMap = leaveBalances.stream()
				.collect(Collectors.toMap(LeaveBalanceDTO::getEmployeeId, LeaveBalanceDTO::getTotalLeaveBalance));

		/** 4️) Aggregate EmployeeHubResponse */
		List<EmployeeHubResponse> employees = use.stream().map(att -> {
			EmployeeHubResponse emp = new EmployeeHubResponse();

			emp.setEmployeeId(att.getEmployeeId());
			emp.setUsername(att.getUsername());
			emp.setDepartment(att.getDepartment());
			emp.setEmail(att.getEmail());
			emp.setPhoneNumber(att.getPhoneNumber());
			emp.setDateOfJoining(att.getDateOfJoining());
			emp.setProfileImage(att.getProfileImage());
			emp.setCreatedByRole(att.getCreatedByRole());
			emp.setCreatedByName(att.getCreatedByName());
			emp.setUserType(att.getUserType());
			emp.setTotalLeaveBalance(leaveMap.getOrDefault(att.getEmployeeId(), 0));

			try {
				UserStatusDTO status = userClient.getEmployeeStatus(att.getEmployeeId());

				emp.setActive(status.isActive());
				emp.setTerminationReason(status.getTerminationReason());
				emp.setTerminatedAt(status.getTerminatedAt());
			} catch (Exception e) {
				emp.setActive(true);
			}
			return emp;

		}).collect(Collectors.toList());

		try {
			CurrentUser currentUser = CurrentUser.getCurrentUser();

			auditFeignClient.logAudit(AuditRequest.builder().level("INFO").user(currentUser.getEmployeeId())
					.role(currentUser.getRole()).action("FETCH_EMPLOYEES").message("Fetched all employees for admin")
					.module("EMPLOYEE_HUB").entity("EmployeeHub").entityId(null).serviceName("employee-hub-service")
					.details("{\"count\":" + employees.size() + "}").build());

		} catch (Exception e) {

		}
		return employees;
	}

	/**
	 * Creates a termination request for an employee.
	 *
	 * PURPOSE: This method allows an ADMIN to request termination of an employee.
	 * It does NOT terminate the employee directly. The request must later be
	 * approved by a SUPER_ADMIN.
	 *
	 * SAFETY CONTROLS: 1. Only ADMIN can create the request. 2. Cannot create
	 * request if employee already terminated. 3. Cannot create duplicate PENDING
	 * request. 4. Cannot create request if termination already approved.
	 *
	 * @param employeeId - Employee to be terminated
	 * @param reason     - Reason for termination
	 */
	public void createTerminationRequest(String employeeId, String reason) {

		// ================= GET CURRENT LOGGED-IN USER =================
		// Fetch authenticated user details from security context
		CurrentUser currentUser = CurrentUser.getCurrentUser();

		// ================= ROLE VALIDATION =================
		// Only ADMIN users are allowed to raise termination requests
		if (!"ADMIN".equalsIgnoreCase(currentUser.getRole())) {
			throw new RuntimeException("Only ADMIN can create termination request");
		}

		// ================= CHECK 1: PREVENT REQUEST FOR TERMINATED USER
		// =================
		// Call user-service to verify employee current status
		UserStatusDTO userStatus = userClient.getEmployeeStatus(employeeId);

		// If employee already inactive, block request creation
		if (!userStatus.isActive()) {
			throw new RuntimeException("Employee already terminated");
		}

		// ================= CHECK 2: PREVENT DUPLICATE PENDING REQUEST
		// =================
		// Ensure there is no existing PENDING request for same employee
		boolean pendingExists = terminationRequestRepository.existsByEmployeeIdAndStatus(employeeId,
				TerminationRequest.Status.PENDING);

		if (pendingExists) {
			throw new RuntimeException("Termination request already pending for this employee");
		}

		// ================= CHECK 3: PREVENT REQUEST AFTER APPROVAL =================
		// If termination already approved earlier, block duplicate request
		boolean approvedExists = terminationRequestRepository.existsByEmployeeIdAndStatus(employeeId,
				TerminationRequest.Status.APPROVED);

		if (approvedExists) {
			throw new RuntimeException("Employee termination already approved");
		}

		// ================= CREATE TERMINATION REQUEST =================
		// Build new request entity
		TerminationRequest request = new TerminationRequest();
		request.setEmployeeId(employeeId);
		request.setReason(reason);
		request.setRequestedBy(currentUser.getEmployeeId());
		request.setStatus(TerminationRequest.Status.PENDING);
		request.setCreatedAt(LocalDateTime.now());

		// Save request in database
		terminationRequestRepository.save(request);

		String title = "Termination Request: ";

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(currentUser.getEmployeeId());
		dto2.setEmployeeId(employeeId);
		dto2.setMessage("Termination request Created: " + LocalDateTime.now());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
	}

	/**
	 * Approves a termination request.
	 *
	 * PURPOSE: This method allows a SUPER_ADMIN to approve a pending termination
	 * request. Once approved: - user-service is called to terminate the employee -
	 * request status becomes APPROVED - audit log is recorded
	 *
	 * SAFETY CONTROLS: 1. Only SUPER_ADMIN can approve. 2. Request must exist. 3.
	 * Cannot approve already APPROVED request. 4. Cannot approve REJECTED request
	 * (if applicable).
	 *
	 * @param requestId - ID of termination request
	 */
	@Transactional
	public void approveTermination(Long requestId) {

		// ================= GET CURRENT USER =================
		CurrentUser currentUser = CurrentUser.getCurrentUser();

		// ================= ROLE VALIDATION =================
		if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN,
					"Only SUPER_ADMIN can approve termination requests");
		}

		// ================= FETCH REQUEST =================
		TerminationRequest request = terminationRequestRepository.findById(requestId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Termination request not found"));

		// ================= PREVENT DOUBLE APPROVAL =================
		if (request.getStatus() == TerminationRequest.Status.APPROVED) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Termination request already approved");
		}

		// ================= CALL USER-SERVICE =================
		userClient.terminateUser(request.getEmployeeId(), request.getReason(), currentUser.getEmployeeId());

		// ================= UPDATE STATUS =================
		request.setStatus(TerminationRequest.Status.APPROVED);
		request.setApprovedBy(currentUser.getEmployeeId());
		request.setApprovedAt(LocalDateTime.now());

		terminationRequestRepository.save(request);

		// ================= AUDIT =================
		auditFeignClient.logAudit(AuditRequest.builder().level("APPROVE").user(currentUser.getEmployeeId())
				.role(currentUser.getRole()).action("APPROVE_TERMINATION")
				.message("Termination approved for employeeId " + request.getEmployeeId()).module("TERMINATION")
				.entity("TerminationRequest").entityId(request.getId().toString()).serviceName("employee-hub").build());

		String title = "Termination Approved: ";

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(currentUser.getEmployeeId());
		dto2.setEmployeeId(request.getEmployeeId());
		dto2.setMessage("Termination request Created: " + LocalDateTime.now());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
	}

	@Transactional
	public void rejectTermination(Long requestId, String rejectionReason) {

		CurrentUser currentUser = CurrentUser.getCurrentUser();

		if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only SUPER_ADMIN can reject termination requests");
		}

		TerminationRequest request = terminationRequestRepository.findById(requestId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Termination request not found"));

		// ONLY PENDING CAN BE REJECTED
		if (request.getStatus() != TerminationRequest.Status.PENDING) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only PENDING requests can be rejected");
		}

		request.setStatus(TerminationRequest.Status.REJECTED);
		request.setApprovedBy(currentUser.getEmployeeId());
		request.setApprovedAt(LocalDateTime.now());

		terminationRequestRepository.save(request);

		String title = "Termination Rejection: ";

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(currentUser.getEmployeeId());
		dto2.setEmployeeId(request.getEmployeeId());
		dto2.setMessage("Termination request Rejected: " + LocalDateTime.now());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
	}
	
	
	public List<TerminationRequestResponse> getPendingTerminationRequests() {

	    CurrentUser currentUser = CurrentUser.getCurrentUser();

	    if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole())) {
	        throw new ResponseStatusException(
	                HttpStatus.FORBIDDEN,
	                "Only SUPER_ADMIN can view termination requests"
	        );
	    }

	    // 1️⃣ Get all users (employees + admins)
	    List<UserResponse> users = userClient.getAdminEmployeees();

	    // 2️⃣ Create employeeId -> username map
	    Map<String, String> nameMap = users.stream()
	            .collect(Collectors.toMap(
	                    UserResponse::getEmployeeId,
	                    UserResponse::getUsername
	            ));

	    // 3️⃣ Fetch pending requests
	    List<TerminationRequest> pendingRequests =
	            terminationRequestRepository.findByStatus(TerminationRequest.Status.PENDING);

	    // 4️⃣ Build response
	    return pendingRequests.stream()
	            .map(req -> TerminationRequestResponse.builder()
	                    .requestId(req.getId())
	                    .employeeId(req.getEmployeeId())
	                    .employeeName(nameMap.getOrDefault(req.getEmployeeId(), "Unknown"))
	                    .reason(req.getReason())
	                    .createdAt(req.getCreatedAt())
	                    .status(req.getStatus().name())
	                    .requestedBy(req.getRequestedBy())
	                    .requestedByName(nameMap.getOrDefault(req.getRequestedBy(), "Unknown"))
	                    .build())
	            .collect(Collectors.toList());
	}
}