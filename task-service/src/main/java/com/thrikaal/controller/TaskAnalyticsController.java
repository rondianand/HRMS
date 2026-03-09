package com.thrikaal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.TaskAnalyticsResponse;
import com.thrikaal.service.TaskAnalyticsService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/task-analytics")
@RequiredArgsConstructor
public class TaskAnalyticsController {

	private final TaskAnalyticsService service;
	 
    
	@GetMapping("/monthly")
    public TaskAnalyticsResponse monthly(
            @RequestParam String employeeId,
            @RequestParam int year,
            @RequestParam int month) {
        return service.getMonthly(employeeId, year, month);
    }
    @GetMapping("/quarterly")
    public TaskAnalyticsResponse quarterly(
            @RequestParam String employeeId,
            @RequestParam int year,
            @RequestParam int quarter) {
        return service.getQuarterly(employeeId, year, quarter);
    }
    @GetMapping("/yearly")
    public TaskAnalyticsResponse yearly(
            @RequestParam String employeeId,
            @RequestParam int year) {
        return service.getYearly(employeeId, year);
    }
}
