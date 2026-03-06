package com.thrikaal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.LeaveAnalyticsResponse;
import com.thrikaal.service.LeaveAnalyticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/leave-analytics")
public class LeaveAnalyticsController {

	private final LeaveAnalyticsService service;

	@GetMapping("/monthly")
	public LeaveAnalyticsResponse monthly(@RequestParam String employeeId, @RequestParam int year,
			@RequestParam int month) {
		return service.getMonthly(employeeId, year, month);
	}

	@GetMapping("/quarterly")
	public LeaveAnalyticsResponse quarterly(@RequestParam String employeeId, @RequestParam int year,
			@RequestParam int quarter) {
		return service.getQuarterly(employeeId, year, quarter);
	}

	@GetMapping("/yearly")
	public LeaveAnalyticsResponse yearly(@RequestParam String employeeId, @RequestParam int year) {
		return service.getYearly(employeeId, year);
	}
	
	
	
	
}
