package com.thrikaal.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeLeaveDTO {
	private String employeeId;
	private String firstName;
	private String lastName;
	private String department;
	private byte[] profileImage;

	private Long leaveId;
	private String category;
	private LocalDate startDate;
	private LocalDate endDate;
	private String duration;
	private String reason;
	private String status;
	private LocalDateTime appliedDate;
}
