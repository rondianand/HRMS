package com.thrikaal.exceptions;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handle PerformanceService custom exception
    @ExceptionHandler(PerformanceServiceException.class)
    public ResponseEntity<Object> handlePerformanceService(PerformanceServiceException ex) {
        log.error("PERFORMANCE_SERVICE_ERROR: {}", ex.getMessage(), ex);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), ex.getErrorCode(), null);
    }

    // Handle invalid input (like wrong periodType or missing required params)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Object> handleInvalidArgument(IllegalArgumentException ex) {
        log.warn("INVALID_ARGUMENT: {}", ex.getMessage());
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), "INVALID_ARGUMENT", null);
    }

    // Handle validation errors from @Valid annotated DTOs
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidationErrors(MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        log.warn("VALIDATION_FAILED: {}", errors);

        return errorResponse(HttpStatus.BAD_REQUEST, "Validation failed", "VALIDATION_ERROR", errors);
    }

    // Handle all other exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneric(Exception ex) {
        log.error("UNEXPECTED_ERROR", ex);
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(), "UNEXPECTED_ERROR", null);
    }

    // Build standard response
    private ResponseEntity<Object> errorResponse(HttpStatus status, String message, String errorCode, Object details) {
        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);
        response.put("code", errorCode);

        if (details != null) {
            response.put("details", details);
        }

        return new ResponseEntity<>(response, status);
    }
}