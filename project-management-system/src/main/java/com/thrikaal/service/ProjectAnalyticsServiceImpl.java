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
	    List<Project> filtered = projectRepository
	            .findActiveProjectsByManagerAndDateRange(employeeId, startDate, endDate);
	 
	    long completed = filtered.stream()
	            .filter(p -> "COMPLETED".equalsIgnoreCase(p.getStatus()))
	            .count();
	 
	    long inProgress = filtered.stream()
	            .filter(p -> "INPROGRESS".equalsIgnoreCase(p.getStatus()))
	            .count();
	 
	    long planning = filtered.stream()
	            .filter(p -> "PLANNING".equalsIgnoreCase(p.getStatus()))
	            .count();
	 
	    long newStatus = filtered.stream()
	            .filter(p -> "NEW".equalsIgnoreCase(p.getStatus()))
	            .count();
	 
	    long deadline = filtered.stream()
	            .filter(p -> "DEADLINE".equalsIgnoreCase(p.getStatus()))
	            .count();
	 
	    long total = completed + inProgress + planning + newStatus + deadline;
	 
	    double completedPer = total == 0 ? 0 : (completed * 100.0) / total;
	    double inProgressPer = total == 0 ? 0 : (inProgress * 100.0) / total;
	    double planningPer = total == 0 ? 0 : (planning * 100.0) / total;
	    double newPer = total == 0 ? 0 : (newStatus * 100.0) / total;
	    double deadlinePer = total == 0 ? 0 : (deadline * 100.0) / total;
	 
	    return ProjectAnalyticsResponse.builder()
	            .completed(completed)
	            .inProgress(inProgress)
	            .planning(planning)
	            .newStatus(newStatus)
	            .deadline(deadline)
	            .completedPercentage(round(completedPer))
	            .inProgressPercentage(round(inProgressPer))
	            .planningPercentage(round(planningPer))
	            .newPercentage(round(newPer))
	            .deadlinePercentage(round(deadlinePer))
	            .build();
	}
	private double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

}
