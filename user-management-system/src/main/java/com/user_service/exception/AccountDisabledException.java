package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class AccountDisabledException extends AppException {

	public AccountDisabledException(String employeeId) {
		super(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "Account is disabled for employeeId: " + employeeId);
	}
}
