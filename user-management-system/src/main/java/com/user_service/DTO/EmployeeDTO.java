package com.user_service.DTO;

import java.time.LocalDate;

import com.user_service.Entity.Role;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EmployeeDTO {
	private String employeeId;
	private LocalDate dateOfJoining;
	private String department;
	private String firstName;
	private String lastName;
	private Role role;
	private byte[] profileImage;
}