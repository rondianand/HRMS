package com.thrikaal.entity;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Table(name = "ticket", uniqueConstraints = { @UniqueConstraint(columnNames = "ticket_id") })
@AllArgsConstructor
@NoArgsConstructor
public class Ticket {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id; // ✅ atomic, MySQL managed

	@Column(name = "ticket_id", unique = true)
	private String ticketId; // INC0012345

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
}