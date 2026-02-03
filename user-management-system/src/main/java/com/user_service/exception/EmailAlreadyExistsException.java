package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class EmailAlreadyExistsException extends AppException {
	public EmailAlreadyExistsException(String email) {
		super(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email already exists: " + email);
	}
}
