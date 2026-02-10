package com.user_service.DTO;

import java.time.LocalDate;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserRegisterRequestDTO {

	@NotBlank
	private String firstName;

	@NotBlank
	private String lastName;

	@Email
	@NotBlank
	private String email;

	@NotBlank
	@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d.*\\d)(?=.*[!@#$%^&*()_+\\-=[\\]{};':\"\\\\|,.<>/?].*[!@#$%^&*()_+\\-=[\\]{};':\"\\\\|,.<>/?]).{8,}$")
	private String password;

	@NotBlank
	private String role;

	@NotBlank
	@Pattern(regexp = "^\\d{6}$")
	private String employeeId;

	@NotBlank
	private String userType;

	private String username;
	private String designation;
	private String department;
	private String phoneNumber;
	private MultipartFile profileImage;
	private String address;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfJoining;
	
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfBirth;
}
