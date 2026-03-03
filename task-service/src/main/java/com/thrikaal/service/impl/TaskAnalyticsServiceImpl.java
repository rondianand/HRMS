package com.thrikaal.service.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.stereotype.Service;

import com.thrikaal.dto.TaskAnalyticsResponse;
import com.thrikaal.enums.TaskStatus;
import com.thrikaal.repo.TaskAssignmentRepository;
import com.thrikaal.repo.TaskRepository;
import com.thrikaal.service.TaskAnalyticsService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskAnalyticsServiceImpl implements TaskAnalyticsService {

	private final TaskAssignmentRepository taskRepository;

	public TaskAnalyticsResponse getMonthly(String employeeId, int year, int month) {
		return calculate(employeeId, year, month, 1);
	}

	public TaskAnalyticsResponse getQuarterly(String employeeId, int year, int quarter) {

		int startMonth = (quarter - 1) * 3 + 1;
		return calculate(employeeId, year, startMonth, 3);
	}

	public TaskAnalyticsResponse getYearly(String employeeId, int year) {
		return calculate(employeeId, year, 1, 12);
	}

	private TaskAnalyticsResponse calculate(String employeeId,
                                        int year,
                                        int startMonth,
                                        int months) {
 
    ZoneId zone = ZoneId.systemDefault();
 
    OffsetDateTime start =
            LocalDate.of(year, startMonth, 1)
                    .atStartOfDay(zone)
                    .toOffsetDateTime();
 
    OffsetDateTime end =
            start.plusMonths(months)
                 .minusSeconds(1);
 
    List<Object[]> result =
            taskRepository.countTasksByStatusAndEmployeeId(
                    employeeId, start, end);
 
    long completed = 0;
    long inProgress = 0;
    long assigned = 0;
 
    for (Object[] row : result) {
 
        TaskStatus status = (TaskStatus) row[0];
        long count = (long) row[1];
 
        switch (status) {
            case COMPLETED -> completed = count;
            case INPROGRESS -> inProgress = count;
            case ASSIGNED -> assigned = count;
        }
    }
 
    long total = completed + inProgress + assigned;
    long inProgressTasks=total-completed;
 
    double completedPer = total == 0 ? 0 :
            (completed * 100.0) / total;
 
    double inProgressPer = total == 0 ? 0 :
            (inProgressTasks * 100.0) / total;
 
    double assignedPer = total == 0 ? 0 :
            (total * 100.0) / total;
 
    return TaskAnalyticsResponse.builder()
            .completed(completed)
            .inProgress(inProgressTasks)
            .assigned(total)
            .completedPercentage(round(completedPer))
            .inProgressPercentage(round(inProgressPer))
            .assignedPercentage(round(assignedPer))
            .build();
}
	private double round(double value) {
		return Math.round(value * 100.0) / 100.0;
	}
}
