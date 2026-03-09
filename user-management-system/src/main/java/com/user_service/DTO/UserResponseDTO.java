package com.user_service.DTO;

import java.time.LocalDate;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserResponseDTO {
	private String employeeId;
	private String email;
	private String firstName;
	private String lastName;
	private String username;
	private String userType;
	private String designation;
	private String department;
	private String role;
	private LocalDate dateOfJoining;
	private LocalDate dateOfBirth;
	private String phoneNumber;
	private String address;
	private String createdByEmployeeId;
	private String createdByRole;
	private String createdByName;
	private String hrEmployeeId;
	private String profileImage;
}