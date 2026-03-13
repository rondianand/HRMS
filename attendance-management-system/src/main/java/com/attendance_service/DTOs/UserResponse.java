package com.attendance_service.DTOs;

import java.time.LocalDate;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserResponse {
	private String employeeId;
	private String username;
	private String department;
	private byte[] profileImage;
	private LocalDate dateOfJoining;
	private String email;
	private String phoneNumber;
	private String createdByRole;
	private String createdByName;
	private String userType;
	private  String role;
}