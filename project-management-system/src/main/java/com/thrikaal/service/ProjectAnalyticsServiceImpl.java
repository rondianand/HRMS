package com.thrikaal.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.thrikaal.dto.ProjectAnalyticsResponse;
import com.thrikaal.entity.Project;
import com.thrikaal.repo.ProjectRepository;


import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectAnalyticsServiceImpl implements ProjectAnalyticsService {

	private final ProjectRepository projectRepository;

	public ProjectAnalyticsResponse getMonthly(String employeeId, int year, int month) {
		return calculate(employeeId, year, month, 1);
	}

	public ProjectAnalyticsResponse getQuarterly(String employeeId, int year, int quarter) {

		int startMonth = (quarter - 1) * 3 + 1;
		return calculate(employeeId, year, startMonth, 3);
	}

	public ProjectAnalyticsResponse getYearly(String employeeId, int year) {
		return calculate(employeeId, year, 1, 12);
	}

	private ProjectAnalyticsResponse calculate(String employeeId, int year, int startMonth, int months) {

		LocalDate startDate = LocalDate.of(year, startMonth, 1);
		LocalDate endDate = startDate.plusMonths(months).minusDays(1);

		// Fetch only relevant projects from DB
		List<Project> filtered = projectRepository.findActiveProjectsByEmployeeAndDateRange(employeeId, startDate,
				endDate);

		long completed = filtered.stream().filter(p -> "COMPLETED".equalsIgnoreCase(p.getStatus())).count();

		long inProgress = filtered.stream().filter(p -> "INPROGRESS".equalsIgnoreCase(p.getStatus())).count();

		long assigned = filtered.stream().filter(p -> "ASSIGNED".equalsIgnoreCase(p.getStatus())).count();

		long total = completed + inProgress + assigned;
		long inProgressTasks = total - completed;

		double completedPer = total == 0 ? 0 : (completed * 100.0) / total;
		double inProgressPer = total == 0 ? 0 : (inProgressTasks * 100.0) / total;
		double assignedPer = total == 0 ? 0 : (total * 100.0) / total;
		
		return ProjectAnalyticsResponse.builder().completed(completed).inProgress(inProgressTasks).assigned(total)
				.completedPercentage(round(completedPer)).inProgressPercentage(round(inProgressPer))
				.assignedPercentage(round(assignedPer)).build();
	}

	private double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

}
