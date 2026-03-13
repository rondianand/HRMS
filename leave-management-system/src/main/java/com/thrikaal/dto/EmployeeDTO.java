package com.thrikaal.dto;

import java.time.LocalDate;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeDTO {
	private String employeeId;
	private LocalDate dateOfJoining;
	private String department;
	private RoleDTO role;
	private String firstName;
	private String lastName;
	private byte[] profileImage;
}