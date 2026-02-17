package com.thrikaal.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeDTO {
	private String employeeId;
	private LocalDate dateOfJoining;
	private String department;
	private String role;
	private String firstName;
	private String lastName;
	private byte[] profileImage;
}
