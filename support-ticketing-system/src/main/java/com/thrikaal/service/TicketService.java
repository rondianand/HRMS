package com.thrikaal.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.thrikaal.SecurityConfig.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.dto.feignclient.*;
import com.thrikaal.entity.Attachment;
import com.thrikaal.entity.Ticket;
import com.thrikaal.feignClient.UserClient;
import com.thrikaal.dto.UserResponse;
import com.thrikaal.repo.AttachmentRepository;
import com.thrikaal.repo.TicketRepository;

import jakarta.transaction.Transactional;

/**
 * Service layer for handling support ticket operations such as creation, status
 * updates, retrieval, attachments, and audit logging.
 */
@Service
public class TicketService {

	@Autowired
	private NotificationClient notificationClient;

	@Autowired
	private TicketRepository ticketRepository;

	@Autowired
	private AttachmentRepository attachmentRepository;

<<<<<<< HEAD
    @Autowired
    private UserClient userClient;

    @Autowired
    private AuditFeignClient auditLogRepository;

    // ================== GENERATE TICKET ID ==================
    private synchronized String generateTicketId() {
        int year = LocalDate.now().getYear();

        // Fetch last ticket ID for current year
        String lastTicketId = ticketRepository.findMaxTicketIdByYear(year);

        int nextNumber = 1;
        if (lastTicketId != null) {
            String[] parts = lastTicketId.split("-");
            nextNumber = Integer.parseInt(parts[2]) + 1;
        }

        return "TICKET-" + year + "-" + String.format("%04d", nextNumber);
    }
=======
	@Autowired
	private FileStorageService fileStorageService;

	@Autowired
	private UserClient userClient;

	@Autowired
	private AuditFeignClient auditLogRepository;

	// ================== GENERATE TICKET ID ==================

	/**
	 * Generates a unique ticket ID in the format: TICKET-<YEAR>-<SEQUENCE>
	 *
	 * Synchronized to prevent duplicate IDs in concurrent requests.
	 */
	private synchronized String generateTicketId() {

		int year = LocalDate.now().getYear();

		// Fetch the latest ticket ID for the current year
		String lastTicketId = ticketRepository.findMaxTicketIdByYear(year);

		int nextNumber = 1;
		if (lastTicketId != null) {
			String[] parts = lastTicketId.split("-");
			nextNumber = Integer.parseInt(parts[2]) + 1;
		}
		return "TICKET-" + year + "-" + String.format("%04d", nextNumber);
	}

	// ================== CREATE TICKET ==================

	/**
	 * Creates a new support ticket along with optional file attachments. All
	 * operations run within a transaction to ensure consistency.
	 */
	@Transactional
	public TicketDTO createTicket(TicketDTO ticketDTO, String employeeId, List<MultipartFile> files)
			throws IOException {

		// Generate unique ticket identifier
		String ticketId = generateTicketId();

		// Build ticket entity
		Ticket ticket = new Ticket();
		ticket.setTicketId(ticketId);
		ticket.setCategory(ticketDTO.getCategory());
		ticket.setType(ticketDTO.getType());
		ticket.setSubject(ticketDTO.getSubject());
		ticket.setIssueDetails(ticketDTO.getIssueDetails());
		ticket.setPriority(ticketDTO.getPriority());
		ticket.setStatus("Pending");
		ticket.setCreationDate(LocalDateTime.now());
		ticket.setEmployeeId(employeeId);

		// Persist ticket
		Ticket savedTicket = ticketRepository.save(ticket);

		// Handle file attachments if provided
		if (files != null && !files.isEmpty()) {

			List<Attachment> attachments = files.stream().map(file -> {
				try {
					Attachment attachment = new Attachment();
					attachment.setTicket(savedTicket);
					attachment.setFileName(file.getOriginalFilename());
					attachment.setFileType(file.getContentType());
					attachment.setFileData(fileStorageService.storeFile(file));
					return attachment;
				} catch (IOException e) {
					e.printStackTrace();
					return null;
				}
			}).collect(Collectors.toList());

			attachmentRepository.saveAll(attachments);
		}

		// Audit ticket creation
		logAudit("CREATE_TICKET",
				"Created ticket with ID " + savedTicket.getTicketId() + " and subject " + ticketDTO.getSubject(),
				"Ticket", savedTicket.getTicketId());
>>>>>>> main

		List<UserResponse> admins = userClient.getEmployeesByRole("ADMIN");

<<<<<<< HEAD
        // Generate unique ticket ID
        String ticketId = generateTicketId();

        Ticket ticket = new Ticket();
        ticket.setTicketId(ticketId);
        ticket.setCategory(ticketDTO.getCategory());
        ticket.setType(ticketDTO.getType());
        ticket.setSubject(ticketDTO.getSubject());
        ticket.setIssueDetails(ticketDTO.getIssueDetails());
        ticket.setPriority(ticketDTO.getPriority());
        ticket.setStatus("Pending");
        ticket.setCreationDate(LocalDateTime.now());
        ticket.setEmployeeId(employeeId);

        // Save ticket
        Ticket savedTicket = ticketRepository.save(ticket);

        // Handle attachments
        if (files != null && !files.isEmpty()) {
            List<Attachment> attachments = files.stream().map(file -> {
                try {
                    Attachment attachment = new Attachment();
                    attachment.setTicket(savedTicket);
                    attachment.setFileName(file.getOriginalFilename());
                    attachment.setFileType(file.getContentType());
                    attachment.setFileData(fileStorageService.storeFile(file));
                    return attachment;
                } catch (IOException e) {
                    e.printStackTrace();
                    return null;
                }
            }).collect(Collectors.toList());
=======
		if (admins == null || admins.isEmpty()) {
			throw new IllegalStateException("No ADMIN found to assign ticket");
		}

		// pick first admin (simple). Later you can do round-robin/least-loaded.
		String adminEmployeeId = admins.get(0).getEmployeeId();

		// assign ticket
		ticket.setAdminId(adminEmployeeId);

		// send notification to that admin
		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(adminEmployeeId);
		dto.setTitle("Ticket Created: " + ticketDTO.getSubject());
		dto.setMessage(ticketDTO.getIssueDetails());
		dto.setEmployeeId(employeeId); // ✅ this is the ADMIN employeeId
>>>>>>> main

		notificationClient.createNotificationForServices(dto);

<<<<<<< HEAD
        // Audit log
        logAudit("CREATE_TICKET",
                "Created ticket with ID " + savedTicket.getTicketId() + " and subject " + ticketDTO.getSubject(),
                "Ticket", savedTicket.getTicketId());
=======
		// Return response DTO
		return new TicketDTO(savedTicket.getTicketId(), savedTicket.getCategory(), savedTicket.getType(),
				savedTicket.getSubject(), savedTicket.getIssueDetails(), savedTicket.getPriority(),
				savedTicket.getEmployeeId(), ticket.getStatus(), null);
	}
>>>>>>> main

	// ================== UPDATE STATUS ==================

<<<<<<< HEAD
    // ================== UPDATE STATUS ==================
    public String updateStatus(String ticketId, String status) {
        Optional<Ticket> ticket = ticketRepository.findByTicketId(ticketId);
=======
	/**
	 * Updates the status of an existing ticket.
	 */
	public String updateStatus(String ticketId, String status) {

		Optional<Ticket> ticket = ticketRepository.findByTicketId(ticketId);

		if (ticket.isPresent()) {

			Ticket existed = ticket.get();
			existed.setStatus(status);
			ticketRepository.save(existed);

			logAudit("UPDATE_STATUS", "Updated ticketId=" + ticketId + " to status=" + status, "Ticket", ticketId);

			List<UserResponse> admins = userClient.getEmployeesByRole("ADMIN");

			if (admins == null || admins.isEmpty()) {
				throw new IllegalStateException("No ADMIN found to assign ticket");
			}

			// pick first admin (simple). Later you can do round-robin/least-loaded.
			String adminEmployeeId = admins.get(0).getEmployeeId();
>>>>>>> main

			// assign ticket
			existed.setAdminId(adminEmployeeId);

<<<<<<< HEAD
            logAudit("UPDATE_STATUS",
                    "Updated ticketId=" + ticketId + " to status=" + status,
                    "Ticket", ticketId);
=======
			NotificationDto dto = new NotificationDto();
>>>>>>> main

			dto.setEmployeeId(existed.getEmployeeId());
			dto.setMessage(existed.getIssueDetails());
			dto.setTitle("Ticket Status Updated For: " + existed.getStatus() + "/n " + existed.getSubject());
			dto.setCreatedBy(adminEmployeeId);
			notificationClient.createNotificationForServices(dto);

<<<<<<< HEAD
    // ================== GET TICKETS BY EMPLOYEE ==================
    public List<TicketDTO> getTicketsByEmployeeId(String employeeId) {
        List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

        logAudit("GET_TICKETS",
                "Fetched tickets for employeeId=" + employeeId,
                "Ticket", null);

        return tickets.stream()
                .map(ticket -> new TicketDTO(ticket.getTicketId(), ticket.getCategory(), ticket.getType(),
                        ticket.getSubject(), ticket.getIssueDetails(), ticket.getPriority(), ticket.getEmployeeId(),
                        null))
                .collect(Collectors.toList());
    }

    // ================== GET RECORDS ==================
    public List<RecordDTO> getRecords(String employeeId) {
        List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

        logAudit("GET_RECORDS",
                "Fetched records for employeeId=" + employeeId,
                "Ticket", null);

        return tickets.stream()
                .map(ticket -> new RecordDTO(ticket.getTicketId(), ticket.getSubject(), ticket.getCategory(),
                        ticket.getType(), ticket.getStatus(), ticket.getCreationDate(), ticket.getPriority()))
                .collect(Collectors.toList());
    }

    // ================== GET TICKETS FOR EMPLOYEES CREATED BY ADMIN ==================
    public List<TicketDTO> getTicketsForAdminEmployees(String adminId) {
        List<UserResponse> employees = userClient.getMyEmployees();

        List<String> employeeIds = employees.stream()
                .filter(emp -> !emp.getEmployeeId().equals(adminId))
                .map(UserResponse::getEmployeeId)
                .toList();

        List<Ticket> tickets = ticketRepository.findByEmployeeIdIn(employeeIds);

        logAudit("GET_ADMIN_TICKETS",
                "Fetched tickets created by adminId=" + adminId,
                "Ticket", null);

        return tickets.stream()
                .map(ticket -> new TicketDTO(ticket.getTicketId(), ticket.getCategory(), ticket.getType(),
                        ticket.getSubject(), ticket.getIssueDetails(), ticket.getPriority(), ticket.getEmployeeId(),
                        null))
                .collect(Collectors.toList());
    }

    // ================== HELPER METHOD FOR AUDIT ==================
    private void logAudit(String action, String message, String entity, String entityId) {
        try {
            CurrentUser currentUser = CurrentUser.getCurrentUser();
            String role = currentUser.getRole();

            AuditRequest auditRequest = AuditRequest.builder()
                    .action(action)
                    .details(message.length() > 2000 ? message.substring(0, 2000) : message)
                    .entity(entity)
                    .entityId(entityId)
                    .ipAddress("N/A")
                    .level("INFO")
                    .message(message.length() > 255 ? message.substring(0, 255) : message)
                    .module("TicketService")
                    .role(role)
                    .serviceName("SUPPORT_TICKET")
                    .user(currentUser.getEmployeeId())
                    .build();

            auditLogRepository.logAudit(auditRequest);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
=======
			return "status updated successfully";

		} else {
			throw new RuntimeException("ticket with this ticket id " + ticketId + " is not present");
		}
	}

	// ================== GET TICKETS BY EMPLOYEE ==================

	/**
	 * Retrieves all tickets created by a specific employee.
	 */
	public List<TicketDTO> getTicketsByEmployeeId(String employeeId) {

		List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

		logAudit("GET_TICKETS", "Fetched tickets for employeeId=" + employeeId, "Ticket", null);

		return tickets.stream()
				.map(ticket -> new TicketDTO(ticket.getTicketId(), ticket.getCategory(), ticket.getType(),
						ticket.getSubject(), ticket.getIssueDetails(), ticket.getPriority(), ticket.getEmployeeId(),
						ticket.getStatus(), null))
				.collect(Collectors.toList());
	}

	// ================== GET RECORDS ==================

	/**
	 * Fetches simplified ticket records for employee dashboard views.
	 */
	public List<RecordDTO> getRecords(String employeeId) {

		List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

		logAudit("GET_RECORDS", "Fetched records for employeeId=" + employeeId, "Ticket", null);

		return tickets.stream()
				.map(ticket -> new RecordDTO(ticket.getTicketId(), ticket.getSubject(), ticket.getCategory(),
						ticket.getType(), ticket.getStatus(), ticket.getCreationDate(), ticket.getPriority()))
				.collect(Collectors.toList());
	}

	// ================== GET TICKETS FOR ADMIN ==================

	/**
	 * Retrieves tickets created by employees under a specific admin.
	 */
	public List<TicketDTO> getTicketsForAdminEmployees(String adminId) {

		List<UserResponse> employees = userClient.getMyEmployees();

		// Exclude admin's own tickets
		List<String> employeeIds = employees.stream().filter(emp -> !emp.getEmployeeId().equals(adminId))
				.map(UserResponse::getEmployeeId).toList();

		List<Ticket> tickets = ticketRepository.findByEmployeeIdIn(employeeIds);

		logAudit("GET_ADMIN_TICKETS", "Fetched tickets created by adminId=" + adminId, "Ticket", null);

		return tickets.stream()
				.map(ticket -> new TicketDTO(ticket.getTicketId(), ticket.getCategory(), ticket.getType(),
						ticket.getSubject(), ticket.getIssueDetails(), ticket.getPriority(), ticket.getEmployeeId(),
						ticket.getStatus(), null))
				.collect(Collectors.toList());
	}

	// ================== AUDIT LOGGING ==================

	/**
	 * Sends audit logs to the audit service. Wrapped in try-catch to avoid
	 * impacting main business flow.
	 */
	private void logAudit(String action, String message, String entity, String entityId) {

		try {
			CurrentUser currentUser = CurrentUser.getCurrentUser();
			String role = currentUser.getRole();

			AuditRequest auditRequest = AuditRequest.builder().action(action)
					.details(message.length() > 2000 ? message.substring(0, 2000) : message).entity(entity)
					.entityId(entityId).ipAddress("N/A").level("INFO")
					.message(message.length() > 255 ? message.substring(0, 255) : message).module("TicketService")
					.role(role).serviceName("SUPPORT_TICKET").user(currentUser.getEmployeeId()).build();

			auditLogRepository.logAudit(auditRequest);

		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
>>>>>>> main
