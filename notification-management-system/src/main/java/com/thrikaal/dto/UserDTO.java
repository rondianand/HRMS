package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserDTO {
	private String employeeId;
	private String email;
	private String department;
}