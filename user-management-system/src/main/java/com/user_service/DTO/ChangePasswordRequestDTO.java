package com.user_service.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangePasswordRequestDTO {

	private String currentPassword;
	private String newPassword;
}
