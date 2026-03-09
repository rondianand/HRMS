package com.thrikaal.entity;

import java.time.LocalDateTime;

import com.thrikaal.enums.NotificationStatus;


import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "notifications_recipients")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationRecipient {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String employeeId;

	@ManyToOne
	@JoinColumn(name = "notification_id")
	private Notification notification;

	private boolean viewed;

	private LocalDateTime assignedAt;
	
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private NotificationStatus status;
}