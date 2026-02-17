package com.thrikaal.exception;

@SuppressWarnings("serial")
public class LeaveDatesOverlapedException extends RuntimeException {
	public LeaveDatesOverlapedException(String msg) {
		super(msg);
	}
}