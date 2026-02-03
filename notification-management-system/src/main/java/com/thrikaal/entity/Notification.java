package com.thrikaal.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@Table(name = "notification")
@NoArgsConstructor
public class Notification {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id; // Primary Key for Notification

	@Column(nullable = false)
	private String employeeId; // New field: Employee ID

	@Column(nullable = false)
	private String message; // The notification message

	private LocalDateTime timestamp; // The time of the notification

	public Notification(String employeeId, String message, LocalDateTime timestamp) {
		super();
		this.employeeId = employeeId;
		this.message = message;
		this.timestamp = timestamp;
	}

}
