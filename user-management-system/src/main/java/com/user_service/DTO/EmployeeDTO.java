package com.user_service.DTO;

import java.time.LocalDate;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeDTO {
	private String employeeId;
	private LocalDate dateOfJoining;
	private String department;

	private String firstName;
	private String lastName;
	private String role;
	private byte[] profileImage;
}