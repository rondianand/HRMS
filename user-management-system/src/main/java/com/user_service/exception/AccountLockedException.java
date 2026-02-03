package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class AccountLockedException extends AppException {

	public AccountLockedException(String employeeId) {
		super(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "Account is locked for employeeId: " + employeeId);
	}
}
