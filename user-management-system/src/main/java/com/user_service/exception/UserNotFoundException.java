package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class UserNotFoundException extends AppException {
	public UserNotFoundException(String employeeId) {
		super(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found with employeeId: " + employeeId);
	}
}
