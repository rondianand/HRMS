package com.thrikaal.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveResponseDTO {
	private String category;
	private String reason;
	private String duration;
	private LocalDate startDate;
	private LocalDate endDate;
	private LocalDateTime appliedDate;
	private String status;
}