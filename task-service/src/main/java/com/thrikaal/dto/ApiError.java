package com.thrikaal.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ApiError {
	private int status;
	private String message;
	private LocalDateTime timestamp;
}