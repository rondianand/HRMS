package com.thrikaal.entity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Ticket {
	
	
	
	@Id
	private String ticketId;

	private String category;
	private String type;
	private String subject;
	private String issueDetails;
	private String priority;
	private String status;
	private String employeeId;
	private LocalDateTime creationDate;

	@OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	private List<Attachment> attachments;
	
	

//	@PrePersist
//	public void generateCustomTicketId() {
//		this.ticketId = generateTicketId();
//	}
//
//	private static final AtomicInteger counter = new AtomicInteger(0);
//
//	public String generateTicketId() {
//		// Get the current year
//		int year = java.time.LocalDate.now().getYear();
//
//		// Generate a sequential ticket number (ensure it's a 4-digit number)
//		int ticketNumber = counter.incrementAndGet();
//
//		// Format ticket ID as TICKET-YYYY-XXXX
//		return "TICKET-" + year + "-" + String.format("%04d", ticketNumber);
//	}
	
	
	
	

}