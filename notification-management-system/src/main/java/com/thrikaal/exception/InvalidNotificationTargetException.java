package com.thrikaal.exception;

@SuppressWarnings("serial")
public class InvalidNotificationTargetException extends RuntimeException {

	public InvalidNotificationTargetException(String message) {
		super(message);
	}
}
