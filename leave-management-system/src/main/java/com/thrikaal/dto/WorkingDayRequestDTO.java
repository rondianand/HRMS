package com.thrikaal.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkingDayRequestDTO {

	private int year;

	private int month;

	private int totalDays;

	private int weekends;

	private int holidays;

	private int workingDays;
}