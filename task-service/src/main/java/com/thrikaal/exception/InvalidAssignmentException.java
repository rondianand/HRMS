package com.thrikaal.exception;

@SuppressWarnings("serial")
public class InvalidAssignmentException extends RuntimeException {

	public InvalidAssignmentException(String message) {
		super(message);
	}
}