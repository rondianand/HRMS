package com.user_service.DTO;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoginResponseDTO {
	private String accessToken;
	private String refreshToken;
	private String email;
	private String role;
}