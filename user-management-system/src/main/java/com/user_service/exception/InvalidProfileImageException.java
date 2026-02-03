package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class InvalidProfileImageException extends AppException {
	public InvalidProfileImageException(String message) {
		super(HttpStatus.BAD_REQUEST, "INVALID_PROFILE_IMAGE", message);
	}

	public static InvalidProfileImageException tooLarge() {
		return new InvalidProfileImageException("Profile image must be under 2MB");
	}

	public static InvalidProfileImageException invalidType(String type) {
		return new InvalidProfileImageException("Only JPG or PNG allowed. Received: " + type);
	}
}
