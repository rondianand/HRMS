package com.thrikaal.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveRequest {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long leaveId;

	private String employeeId;
	private String category;
	private LocalDate startDate;
	private LocalDate endDate;
	private String reason;
	private String status;
	private String duration;
	private LocalDateTime appliedDate;
	private String adminId;

	@Lob
	@Column(columnDefinition = "LONGBLOB")
	private byte[] attachment;
}