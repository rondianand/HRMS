package com.thrikaal.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.dto.RecordDTO;
import com.thrikaal.dto.TicketDTO;
import com.thrikaal.service.TicketService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PutMapping;

/**
 * REST controller for handling ticket-related operations.
 *
 * Responsibilities: - Ticket creation with optional file attachments - Fetching
 * tickets for employees - Fetching records associated with tickets - Updating
 * ticket status - Admin-specific ticket views
 */
@RestController
@Slf4j
@RequestMapping("/tickets")
public class TicketController {

	/** Service layer handling ticket business logic */
	@Autowired
	private TicketService ticketService;

	/**
	 * Retrieves the currently authenticated user from the security context.
	 *
	 * @return CurrentUser containing employee and role information
	 * @throws RuntimeException if authentication is missing or invalid
	 */
	private CurrentUser currentUser() {

		var auth = SecurityContextHolder.getContext().getAuthentication();

		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}

		return (CurrentUser) auth.getPrincipal();
	}

	/**
	 * Creates a new ticket with optional file attachments.
	 *
	 * Ticket data is received as JSON string to support multipart/form-data
	 * requests with file uploads.
	 */
	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createTicket(@RequestPart("ticket") String ticketJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files) throws IOException {

		// Convert incoming JSON string to TicketDTO
		ObjectMapper mapper = new ObjectMapper();
		TicketDTO ticketDTO = mapper.readValue(ticketJson, TicketDTO.class);

		// EmployeeId extracted from authenticated context (token/header)
		String employeeId = currentUser().getEmployeeId();

		return ResponseEntity.ok(ticketService.createTicket(ticketDTO, employeeId, files));
	}

	/**
	 * Fetches all tickets created by the currently logged-in employee.
	 */
	@GetMapping("/get-tickets")
	public ResponseEntity<List<TicketDTO>> getTicketsByEmployee() {

		String employeeId = currentUser().getEmployeeId();

		return ResponseEntity.ok(ticketService.getTicketsByEmployeeId(employeeId));
	}

	/**
	 * Fetches ticket-related records for the logged-in employee.
	 *
	 * Used for viewing ticket history or associated activities.
	 */
	@GetMapping("/get-records")
	public ResponseEntity<List<RecordDTO>> getRecords() {

		String employeeId = currentUser().getEmployeeId();

		log.info("[DEBUG] EmployeeId from token/header = {}", employeeId);

		List<RecordDTO> records = ticketService.getRecords(employeeId);

		log.info("[DEBUG] Number of records fetched = {}", records.size());

		return ResponseEntity.ok(records);
	}

	/**
	 * Updates the status of a ticket.
	 *
	 * Typically used by admins or authorized users to move tickets across states
	 * (OPEN, IN_PROGRESS, CLOSED).
	 */
	@PutMapping("update/status/{id}")
	public ResponseEntity<String> putMethodName(@PathVariable String id, @RequestParam String status) {

		return ResponseEntity.ok(ticketService.updateStatus(id, status));
	}
	
	
	// ================== NEW ENDPOINT FOR ADMIN ==================
    @GetMapping("/admin/employee-tickets")
    public ResponseEntity<List<TicketDTO>> getTicketsForAdminEmployees() {
        String adminId = currentUser().getEmployeeId();
        log.info("[DEBUG] AdminId from token/header = {}", adminId);

        List<TicketDTO> tickets = ticketService.getTicketsForAdminEmployees(adminId);
        log.info("[DEBUG] Number of tickets fetched for admin's employees = {}", tickets.size());

        return ResponseEntity.ok(tickets);
    }

	// ================== ADMIN ENDPOINTS ==================

	/**
	 * Fetches tickets raised by employees reporting to the logged-in admin.
	 *
	 * Used in admin dashboards to manage subordinate tickets.
	 */
	@GetMapping("/admin/employee-tickets")
	public ResponseEntity<List<TicketDTO>> getTicketsForAdminEmployees() {

		String adminId = currentUser().getEmployeeId();

		log.info("[DEBUG] AdminId from token/header = {}", adminId);

		List<TicketDTO> tickets = ticketService.getTicketsForAdminEmployees(adminId);

		log.info("[DEBUG] Number of tickets fetched for admin's employees = {}", tickets.size());

		return ResponseEntity.ok(tickets);
	}
}