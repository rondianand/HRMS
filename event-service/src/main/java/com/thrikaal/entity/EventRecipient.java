package com.thrikaal.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

import lombok.*;

@Entity
@Table(name = "event_recipients")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventRecipient {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String employeeId;

	@ManyToOne
	@JoinColumn(name = "event_id")
	private Event event;

	private boolean viewed;

	private LocalDateTime assignedAt;
}