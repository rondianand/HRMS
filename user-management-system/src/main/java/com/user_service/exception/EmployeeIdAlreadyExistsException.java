package com.user_service.exception;

import org.springframework.http.HttpStatus;

@SuppressWarnings("serial")
public class EmployeeIdAlreadyExistsException extends AppException {
	public EmployeeIdAlreadyExistsException(String employeeId) {
		super(HttpStatus.CONFLICT, "EMPLOYEE_ID_ALREADY_EXISTS", "Employee ID already exists: " + employeeId);
	}
}
