package com.thrikaal.entity;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@Table(name = "ticket", uniqueConstraints = { @UniqueConstraint(columnNames = "ticket_id") })
@AllArgsConstructor
@NoArgsConstructor
public class Ticket {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "ticket_id", unique = true)
	private String ticketId;

	private String category;
	private String type;
	private String subject;
	private String issueDetails;
	private String priority;
	private String status;
	private String employeeId;
	private LocalDateTime creationDate;
	private String adminId;

	@OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	private List<Attachment> attachments;
}