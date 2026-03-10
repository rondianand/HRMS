package com.thrikaal.service;

import com.thrikaal.dto.ProjectAnalyticsResponse;

public interface ProjectAnalyticsService {

	ProjectAnalyticsResponse getMonthly(String employeeId, int year, int month);

	ProjectAnalyticsResponse getQuarterly(String employeeId, int year, int quarter);

	ProjectAnalyticsResponse getYearly(String employeeId, int year);

}
