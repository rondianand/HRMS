package com.user_service.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;
import java.util.Map;

@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiError {
	Instant timestamp;
	int status;
	String error;
	String code;
	String message;
	String path;
	Map<String, String> fieldErrors;
}