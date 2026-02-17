package com.user_service.DTO;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChangePasswordRequestDTO {
	private String currentPassword;
	private String newPassword;
}