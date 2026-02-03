package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class ImageUploadFailedException extends AppException {
	public ImageUploadFailedException() {
		super(HttpStatus.INTERNAL_SERVER_ERROR, "IMAGE_UPLOAD_FAILED", "Image upload failed");
	}
}
