package com.thrikaal.dto;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveRequestDTO {
	private String employeeId;
	private String category;
	private LocalDate startDate;
	private LocalDate endDate;
	private String reason;
}
