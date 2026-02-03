package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class AuthenticationServiceException extends AppException {

	public AuthenticationServiceException(String message) {
		super(HttpStatus.INTERNAL_SERVER_ERROR, "AUTH_SERVICE_ERROR", "Authentication service failed");
	}

	public AuthenticationServiceException() {
		super(HttpStatus.INTERNAL_SERVER_ERROR, "AUTH_SERVICE_ERROR", "Authentication service failed");
	}
}
