package com.thrikaal.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
