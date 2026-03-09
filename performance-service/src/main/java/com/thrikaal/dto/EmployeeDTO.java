package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeDTO {
	private String employeeId;
	private String department;
	private String username;
	private RoleDTO role;
}