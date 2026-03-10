package com.thrikaal.exceptions;

import lombok.Getter;

/**
 * Custom exception to handle all service-level errors
 * in PerformanceService.
 */
@Getter
public class PerformanceServiceException extends RuntimeException {

    private final String errorCode;

    public PerformanceServiceException(String message) {
        super(message);
        this.errorCode = "PERFORMANCE_SERVICE_ERROR";
    }

    public PerformanceServiceException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "PERFORMANCE_SERVICE_ERROR";
    }

    public PerformanceServiceException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public PerformanceServiceException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
}