package com.thrikaal.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiError {
	private int status;
	private String message;
	private LocalDateTime timestamp;
}