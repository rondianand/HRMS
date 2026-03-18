package com.user_service.DTO;

import java.time.LocalDate;

import org.springframework.web.multipart.MultipartFile;

import com.user_service.Entity.Role;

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
	
	// NEW FIELDS - Add these
    private String email;              // Missing from original DTO
    private String location;            // Missing from original DTO
    private String username;            // Missing from original DTO
    private Role role;                // Missing from original DTO
    private LocalDate dateOfJoining;       // Missing from original DTO
    private LocalDate dateOfBirth;         // Missing from original DTO
}
