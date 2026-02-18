package com.thrikaal.exception;

@SuppressWarnings("serial")
public class LeaveEndDateException extends RuntimeException {
	public LeaveEndDateException(String msg) {
		super(msg);
	}
}