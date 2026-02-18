package com.thrikaal.exception;

@SuppressWarnings("serial")
public class InsufficientLeaveBalanceException extends RuntimeException {
	public InsufficientLeaveBalanceException(String msg) {
		super(msg);
	}
}