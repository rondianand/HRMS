package com.thrikaal.exception;

@SuppressWarnings("serial")
public class LeaveDatesInPastException extends RuntimeException {
	public LeaveDatesInPastException(String message) {
		super(message);
	}
}