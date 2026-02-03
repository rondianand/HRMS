package com.user_service.DTO;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequestDTO {

	@NotBlank(message = "Employee ID cannot be empty")
	private String email;

	@NotBlank(message = "Password cannot be empty")
	private String password;

}
