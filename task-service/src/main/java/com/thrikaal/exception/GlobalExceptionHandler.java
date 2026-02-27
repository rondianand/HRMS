package com.thrikaal.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<Object> handleTaskNotFound(TaskNotFoundException ex) {
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage(),null);
    }

    @ExceptionHandler(TeamNotFoundException.class)
    public ResponseEntity<Object> handleTeamNotFound(TeamNotFoundException ex) {
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage(),null);
    }

    @ExceptionHandler(InvalidAssignmentException.class)
    public ResponseEntity<Object> handleInvalidAssignment(InvalidAssignmentException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(),null);
    }

    @ExceptionHandler(DepartmentRequiredException.class)
    public ResponseEntity<Object> handleDepartmentRequired(DepartmentRequiredException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(),null);
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<Object> handleEmployeeNotFound(EmployeeNotFoundException ex) {
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage(),null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleGeneric(Exception ex) {
        return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage(),null);
    }
    
 // ✅ VALIDATION HANDLER ADDED
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleValidation(MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            errors.put(error.getField(), error.getDefaultMessage());
        }

        return errorResponse(HttpStatus.BAD_REQUEST, "Validation failed", errors);
    }

    private ResponseEntity<Object> errorResponse(HttpStatus status, String message, Object details) {

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", status.value());
        response.put("error", status.getReasonPhrase());
        response.put("message", message);

        if (details != null) {
            response.put("details", details);
        }

        return new ResponseEntity<>(response, status);
    }
}