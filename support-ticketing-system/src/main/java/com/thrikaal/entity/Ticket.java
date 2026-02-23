package com.thrikaal.entity;

import java.time.LocalDateTime;
import java.util.List;
<<<<<<< HEAD
=======

>>>>>>> main
import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "ticket", uniqueConstraints = @UniqueConstraint(columnNames = "ticket_id"))
public class Ticket {
<<<<<<< HEAD

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // DB-managed PK
    private Long id;

    @Column(name = "ticket_id", unique = true, nullable = false)
    private String ticketId; // Custom format: TICKET-YYYY-XXXX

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
=======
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
>>>>>>> main
