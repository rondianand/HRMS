package com.examployee_hub.Controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.examployee_hub.DTO.EmployeeHubResponse;
import com.examployee_hub.DTO.TerminationRequestResponse;
import com.examployee_hub.service.EmployeeHubService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin-hub")
@RequiredArgsConstructor
public class EmployeeHubController {
	private final EmployeeHubService employeeHubService;

	/**
	 * GET /api/admin-hub/employees Returns a list of all employees created by the
	 * admin, including attendance, leave, and user status (active / terminated)
	 */
	@GetMapping("/employees")
	public ResponseEntity<List<EmployeeHubResponse>> getEmployeesForAdmin() {
		List<EmployeeHubResponse> employees = employeeHubService.getEmployeesForAdmin();

		return ResponseEntity.ok(employees);
	}

	@GetMapping("/termination-requests")

	public ResponseEntity<List<TerminationRequestResponse>> getPendingTerminationRequests() {
	 
	    List<TerminationRequestResponse> requests =

	            employeeHubService.getPendingTerminationRequests();
	 
	    return ResponseEntity.ok(requests);

	}
	 
	
	@PostMapping("/termination-request")
	public ResponseEntity<String> createRequest(@RequestParam String employeeId, @RequestParam String reason) {

		employeeHubService.createTerminationRequest(employeeId, reason);

		return ResponseEntity.ok("Termination request created");
	}

	/**
	 * APPROVE termination request
	 */

	@PostMapping("/approve/{requestId}")
	public ResponseEntity<String> approve(@PathVariable Long requestId) {

		employeeHubService.approveTermination(requestId);

		return ResponseEntity.ok("Termination approved");
	}

	/**
	 * REJECT termination request
	 */
	@PostMapping("/reject/{requestId}")
	public ResponseEntity<String> reject(@PathVariable Long requestId,
			@RequestParam(required = false) String rejectionReason) {

		employeeHubService.rejectTermination(requestId, rejectionReason);
		return ResponseEntity.ok("Termination rejected");
	}
}