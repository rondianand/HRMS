package com.user_service.DTO;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentEmployeeCountDTO {
	private String department;
	private Long employeeCount;
}