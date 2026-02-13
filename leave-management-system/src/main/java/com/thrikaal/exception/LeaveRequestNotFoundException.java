package com.thrikaal.exception;

public class LeaveRequestNotFoundException extends RuntimeException{
	public LeaveRequestNotFoundException(String msg) {
		super(msg);
	}
}
