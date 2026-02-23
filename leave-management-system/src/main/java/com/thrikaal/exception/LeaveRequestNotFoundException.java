package com.thrikaal.exception;

@SuppressWarnings("serial")
public class LeaveRequestNotFoundException extends RuntimeException {
	public LeaveRequestNotFoundException(String msg) {
		super(msg);
	}
}