package com.thrikaal.service;

import com.thrikaal.dto.LeaveAnalyticsResponse;

public interface LeaveAnalyticsService {

	LeaveAnalyticsResponse getMonthly(String employeeId, int year, int month);

	LeaveAnalyticsResponse getQuarterly(String employeeId, int year, int quarter);

	LeaveAnalyticsResponse getYearly(String employeeId, int year);

}
