package com.thrikaal.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(LeaveRequestNotFoundException.class)
    public ResponseEntity<String> handleLeaveRequestNotFound(LeaveRequestNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
        					 .body(ex.getMessage());
    }
	
	@ExceptionHandler(LeaveDatesNotFoundException.class)
    public ResponseEntity<String> handleLeaveDatesNotFound(LeaveDatesNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
        					 .body(ex.getMessage());
    }
	
	@ExceptionHandler(LeaveEndDateException.class)
    public ResponseEntity<String> handleLeaveEndDate(LeaveEndDateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        					 .body(ex.getMessage());
    }
	
	@ExceptionHandler(LeaveDatesOverlapedException.class)
    public ResponseEntity<String> handleLeaveDatesOverlap(LeaveDatesOverlapedException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        					 .body(ex.getMessage());
    }
}
