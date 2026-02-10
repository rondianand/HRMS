package com.user_service.DTO;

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

	private String firstName;
	private String lastName;
	private byte[] profileImage;
}
