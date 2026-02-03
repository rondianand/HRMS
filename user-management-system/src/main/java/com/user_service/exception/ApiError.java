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
	String error; // e.g. "BAD_REQUEST"
	String code; // e.g. "EMAIL_ALREADY_EXISTS"
	String message; // human readable
	String path; // request path
	Map<String, String> fieldErrors; // for validation errors (optional)
}
