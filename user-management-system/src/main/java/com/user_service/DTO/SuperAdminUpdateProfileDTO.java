package com.user_service.DTO;

import org.springframework.web.multipart.MultipartFile;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SuperAdminUpdateProfileDTO {

	private String firstName;
	private String lastName;

	private String phoneNumber;

	private MultipartFile profileImage;
	private String address;
	private String department;
	@Column(unique = true, nullable = false)
	private String employeeId;


	private String userType;
	private String designation;
}
