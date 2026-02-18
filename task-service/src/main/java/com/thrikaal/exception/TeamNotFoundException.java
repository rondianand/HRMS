package com.thrikaal.exception;

@SuppressWarnings("serial")
public class TeamNotFoundException extends RuntimeException {

	public TeamNotFoundException(String message) {
		super(message);
	}
}