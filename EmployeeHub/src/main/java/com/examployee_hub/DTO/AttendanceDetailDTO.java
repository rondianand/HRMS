package com.examployee_hub.DTO;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceDetailDTO {
	private String locationName;
	private LocalDate date;
	private String status;
	private String totalHours;
	private String timeIn;
	private String timeOut;
}
