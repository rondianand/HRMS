package com.user_service.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

	// Handle all AppExceptions (your custom ones)
	@ExceptionHandler(AppException.class)
	public ResponseEntity<ApiError> handleAppException(AppException ex, HttpServletRequest request) {
		HttpStatus status = ex.getStatus();

		ApiError body = ApiError.builder().timestamp(Instant.now()).status(status.value())
				.error(status.getReasonPhrase()).code(ex.getCode()).message(ex.getMessage())
				.path(request.getRequestURI()).build();

		return ResponseEntity.status(status).body(body);
	}

	// Validation errors (@Valid)
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> fieldErrors = new HashMap<>();
		ex.getBindingResult().getFieldErrors().forEach(err -> fieldErrors.put(err.getField(), err.getDefaultMessage()));

		ApiError body = ApiError.builder().timestamp(Instant.now()).status(HttpStatus.BAD_REQUEST.value())
				.error(HttpStatus.BAD_REQUEST.getReasonPhrase()).code("VALIDATION_ERROR")
				.message("Invalid request data").path(request.getRequestURI()).fieldErrors(fieldErrors).build();

		return ResponseEntity.badRequest().body(body);
	}

	// Login failures (optional, since you use AuthenticationManager)
	@ExceptionHandler(BadCredentialsException.class)
	public ResponseEntity<ApiError> handleBadCredentials(BadCredentialsException ex, HttpServletRequest request) {
		ApiError body = ApiError.builder().timestamp(Instant.now()).status(HttpStatus.UNAUTHORIZED.value())
				.error(HttpStatus.UNAUTHORIZED.getReasonPhrase()).code("INVALID_CREDENTIALS")
				.message("Invalid employeeId or password").path(request.getRequestURI()).build();

		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
	}

	// Fallback (any unexpected exception)
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiError> handleUnexpected(Exception ex, HttpServletRequest request) {
		ApiError body = ApiError.builder().timestamp(Instant.now()).status(HttpStatus.INTERNAL_SERVER_ERROR.value())
				.error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase()).code("INTERNAL_ERROR")
				.message("Something went wrong").path(request.getRequestURI()).build();

		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
	}
}
