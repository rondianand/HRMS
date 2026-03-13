package com.user_service.DTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * resonse to send to project service via feign client by chandrabose
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProjectManagerResponseDTO {

	private Long id;
	private String employeeId;
	private String firstName;
	private String lastName;
	private String email;
	private String department;
	private String designation;
}