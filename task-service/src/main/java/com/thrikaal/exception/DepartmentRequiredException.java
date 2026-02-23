package com.thrikaal.exception;

@SuppressWarnings("serial")
public class DepartmentRequiredException extends RuntimeException {

	public DepartmentRequiredException(String message) {
		super(message);
	}
}