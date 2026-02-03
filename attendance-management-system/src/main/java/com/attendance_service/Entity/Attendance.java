package com.attendance_service.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attendance {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	private String employeeId;

	@Column(nullable = true) // <-- this is NOT NULL
	private String email;

	private String Department;

	private LocalDate date; // Attendance date

	private LocalDateTime timeIn;
	private LocalDateTime timeOut;

	private Double latitude;
	private Double longitude;

	private String locationName;

	private String status; // Present | Late | Absent
	private String totalHours; // HH:mm:ss
}
