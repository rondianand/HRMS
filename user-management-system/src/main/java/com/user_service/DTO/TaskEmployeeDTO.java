package com.user_service.DTO;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskEmployeeDTO {
	private String employeeId;
	private String firstName;
	private String lastName;
	private String email;
	private boolean active;
	private String department;
}