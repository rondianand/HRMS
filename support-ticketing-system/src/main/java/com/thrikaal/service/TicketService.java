package com.thrikaal.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.thrikaal.dto.RecordDTO;
import com.thrikaal.dto.TicketDTO;
import com.thrikaal.entity.Attachment;
import com.thrikaal.entity.Ticket;
import com.thrikaal.repo.AttachmentRepository;
import com.thrikaal.repo.TicketRepository;

import jakarta.transaction.Transactional;

@Service
public class TicketService {

	@Autowired
	private TicketRepository ticketRepository;

	@Autowired
	private AttachmentRepository attachmentRepository;

	@Autowired
	private FileStorageService fileStorageService;

	// Method to create a new ticket with file attachments
	@Transactional
	public TicketDTO createTicket(TicketDTO ticketDTO, String employeeId, List<MultipartFile> files)
			throws IOException {

		Ticket ticket = new Ticket();
		ticket.setCategory(ticketDTO.getCategory());
		ticket.setType(ticketDTO.getType());
		ticket.setSubject(ticketDTO.getSubject());
		ticket.setIssueDetails(ticketDTO.getIssueDetails());
		ticket.setPriority(ticketDTO.getPriority());
		ticket.setStatus("Pending");
		ticket.setCreationDate(LocalDateTime.now());
		ticket.setEmployeeId(employeeId); // Set employee ID from token

		// 1️) Save first → MySQL generates ID
	    Ticket savedTicket = ticketRepository.save(ticket);

	    // 2️) Generate ServiceNow-style number
	    String number = String.format("INC%07d", savedTicket.getId());

	    savedTicket.setTicketId(number);

	    // 3️) Update ticket number
	    ticketRepository.save(savedTicket);
	    
	    
		// Handle file attachments
		if (files != null && !files.isEmpty()) {
			List<Attachment> attachments = files.stream().map(file -> {
				try {
					Attachment attachment = new Attachment();
					attachment.setTicket(savedTicket);
					attachment.setFileName(file.getOriginalFilename());
					attachment.setFileType(file.getContentType());
					attachment.setFileData(fileStorageService.storeFile(file)); // Store file data as byte array
					return attachment;
				} catch (IOException e) {
					e.printStackTrace();
					return null;
				}
			}).collect(Collectors.toList());

			attachmentRepository.saveAll(attachments);
		}

		return new TicketDTO(savedTicket.getTicketId(), savedTicket.getCategory(), savedTicket.getType(),
				savedTicket.getSubject(), savedTicket.getIssueDetails(), savedTicket.getPriority(),
				savedTicket.getEmployeeId(), null);
	}

	// Get all tickets for a specific employee (by employee ID)
	public List<TicketDTO> getTicketsByEmployeeId(String employeeId) {
		List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

		return tickets.stream()
				.map(ticket -> new TicketDTO(ticket.getTicketId(), ticket.getCategory(), ticket.getType(),
						ticket.getSubject(), ticket.getIssueDetails(), ticket.getPriority(), ticket.getEmployeeId(),
						null // Assuming no attachments for simplicity, can be expanded
				)).collect(Collectors.toList());
	}

	// Get all records
	public List<RecordDTO> getRecords(String employeeId) {
		List<Ticket> tickets = ticketRepository.findByEmployeeId(employeeId);

		return tickets.stream()
				.map(ticket -> new RecordDTO(ticket.getTicketId(), ticket.getSubject(), ticket.getCategory(),
						ticket.getType(), ticket.getStatus(), ticket.getCreationDate(), ticket.getPriority()))
				.collect(Collectors.toList());
	}

	public String updateStatus(String ticketId, String status) {

		Optional<Ticket> ticket = ticketRepository.findByTicketId(ticketId);

		if (ticket.isPresent()) {
			Ticket existed = ticket.get();
			existed.setStatus(status);
			ticketRepository.save(existed);

			return "status updated successfully";
		} else {
			throw new RuntimeException("ticket with this ticket id " + ticketId + " is not present");
		}

	}
}