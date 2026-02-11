package com.examployee_hub.DTO;

import java.time.LocalDate;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeHubResponse {
	private String employeeId;
	private String username;
	private String department;
	private String email;
	private String phoneNumber;
	private LocalDate dateOfJoining;
	private byte[] profileImage;
	private String locationName;
	private String createdByRole;
	private String createdByName;
	private int totalLeaveBalance;
	private String userType;
	private boolean active;
	private String terminationReason;
	private LocalDateTime terminatedAt;
}
