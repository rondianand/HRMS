package com.thrikaal.exception;

public class LeaveDatesOverlapedException extends RuntimeException {
	public LeaveDatesOverlapedException(String msg) {
		super(msg);
	}
}
