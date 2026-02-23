package com.thrikaal.dto;

import java.util.List;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PerformanceDashboardDTO {
	private List<DepartmentPerformanceDTO> departmentPerformance;
	private List<EmployeePerformanceDTO> employeePerformance;
	private List<TaskPerformanceDTO> topPerformers;
	private List<TaskPerformanceDTO> lowPerformers;
}