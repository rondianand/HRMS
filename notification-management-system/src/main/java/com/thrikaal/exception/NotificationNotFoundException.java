package com.thrikaal.exception;

@SuppressWarnings("serial")
public class NotificationNotFoundException extends RuntimeException {

	public NotificationNotFoundException(String message) {
		super(message);
	}
}
