package com.attendance_service.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String employeeId;

	@Column(nullable = true)
	private String email;

	private String department;

	private LocalDate date;

	private LocalDateTime timeIn;
	private LocalDateTime timeOut;

	private Double latitude;
	private Double longitude;

	private String locationName;

	private String status;
	private String totalHours;
}