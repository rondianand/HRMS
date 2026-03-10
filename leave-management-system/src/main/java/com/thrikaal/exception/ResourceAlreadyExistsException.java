package com.thrikaal.exception;

@SuppressWarnings("serial")
public class ResourceAlreadyExistsException extends RuntimeException {

	public ResourceAlreadyExistsException(String message) {
		super(message);
	}
}