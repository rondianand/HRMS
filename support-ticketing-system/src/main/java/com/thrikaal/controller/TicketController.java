package com.thrikaal.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.dto.RecordDTO;
import com.thrikaal.dto.TicketDTO;
import com.thrikaal.service.TicketService;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.PutMapping;

@RestController
@Slf4j
@RequestMapping("/tickets")
public class TicketController {

	@Autowired
	private TicketService ticketService;

	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<?> createTicket(@RequestPart("ticket") String ticketJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files) throws IOException {

		ObjectMapper mapper = new ObjectMapper();
		TicketDTO ticketDTO = mapper.readValue(ticketJson, TicketDTO.class);
		String employeeId = currentUser().getEmployeeId(); // to validate token

		return ResponseEntity.ok(ticketService.createTicket(ticketDTO, employeeId, files));
	}

//    // Endpoint to create a new ticket with file attachments
//    @PostMapping(
//    	    value = "/create",
//    	    consumes = MediaType.MULTIPART_FORM_DATA_VALUE
//    	)
//    	public ResponseEntity<?> createFlexibleTicket(
//    	        @RequestPart("ticket") TicketDTO ticketDTO,
//    	        @RequestPart(value = "files", required = false) List<MultipartFile> files
//    	) throws IOException {
//
//    	    return ResponseEntity.ok(ticketService.createTicket(ticketDTO, files));
//    	}

//    @PostMapping("/create")
//    public ResponseEntity<?> createTicketFlexible(
//            @RequestPart(value = "ticket", required = false) TicketDTO ticketDTO,
//            @RequestPart(value = "files", required = false) List<MultipartFile> files,
//            @RequestBody(required = false) TicketDTO ticketBody
//    ) throws IOException {
//
//        // Determine the actual ticketDTO depending on how the request was sent
//        TicketDTO actualTicket = ticketDTO != null ? ticketDTO : ticketBody;
//
//        if (actualTicket == null) {
//            return ResponseEntity.badRequest().body("Ticket data is required");
//        }
//
//        return ResponseEntity.ok(ticketService.createTicket(actualTicket, files));
//    }

	// Endpoint to get all tickets for a specific employee
	@GetMapping("/get-tickets")
	public ResponseEntity<List<TicketDTO>> getTicketsByEmployee() {
		String employeeId = currentUser().getEmployeeId(); // to validate token
		return ResponseEntity.ok(ticketService.getTicketsByEmployeeId(employeeId));
	}

	@GetMapping("/get-records")
	public ResponseEntity<List<RecordDTO>> getRecords() {
	    String employeeId = currentUser().getEmployeeId(); 
	    log.info("[DEBUG] EmployeeId from token/header = {}", employeeId);

	    List<RecordDTO> records = ticketService.getRecords(employeeId);
	    log.info("[DEBUG] Number of records fetched = {}", records.size());

	    return ResponseEntity.ok(records);
	}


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

}