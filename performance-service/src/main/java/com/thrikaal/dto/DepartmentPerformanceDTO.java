package com.thrikaal.dto;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DepartmentPerformanceDTO {
	private String department;
	private int employees;
	private double avgKpi;
	private double attendance;
	private String tasks;
	private double avgRating;
}