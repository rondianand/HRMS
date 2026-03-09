package com.thrikaal.service;

import com.thrikaal.dto.TaskAnalyticsResponse;

public interface TaskAnalyticsService {

	TaskAnalyticsResponse getMonthly(String employeeId, int year, int month);

	TaskAnalyticsResponse getQuarterly(String employeeId, int year, int quarter);

	TaskAnalyticsResponse getYearly(String employeeId, int year);

}
