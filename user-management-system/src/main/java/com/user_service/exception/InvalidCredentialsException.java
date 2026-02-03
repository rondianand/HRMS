package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class InvalidCredentialsException extends AppException {

	public InvalidCredentialsException(String string) {
		super(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid employeeId or password");
	}
}
