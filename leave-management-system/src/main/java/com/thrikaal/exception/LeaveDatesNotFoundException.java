package com.thrikaal.exception;

@SuppressWarnings("serial")
public class LeaveDatesNotFoundException extends RuntimeException {

	public LeaveDatesNotFoundException(String msg) {
		super(msg);
	}
}