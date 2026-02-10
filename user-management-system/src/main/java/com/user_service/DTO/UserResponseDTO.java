package com.user_service.DTO;

import java.time.LocalDate;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class UserResponseDTO {

	private String employeeId;
	private String email;
	private String firstName;
	private String lastName;
	private String username;
	private String userType; // Employee, Manager, HR, etc.
	private String designation;
	private String department;
	private String role; // Role name
	private LocalDate dateOfJoining;
	private String phoneNumber;
	private String address;
	// Creator info
	private String createdByEmployeeId;
	private String createdByRole;
	private String createdByName;

	// HR info
	private String hrEmployeeId;

	// Optional: profile image as Base64 string (frontend-friendly)
	private String profileImage;
}
