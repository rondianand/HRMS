package com.thrikaal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.ProjectAnalyticsResponse;

import com.thrikaal.service.ProjectAnalyticsService;


import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/project-analytics")
@RequiredArgsConstructor
public class ProjectAnalyticsController {

	private final ProjectAnalyticsService service;
	 
    
	@GetMapping("/monthly")
    public ProjectAnalyticsResponse monthly(
            @RequestParam String employeeId,
            @RequestParam int year,
            @RequestParam int month) {
        return service.getMonthly(employeeId, year, month);
    }
    @GetMapping("/quarterly")
    public ProjectAnalyticsResponse quarterly(
            @RequestParam String employeeId,
            @RequestParam int year,
            @RequestParam int quarter) {
        return service.getQuarterly(employeeId, year, quarter);
    }
    @GetMapping("/yearly")
    public ProjectAnalyticsResponse yearly(
            @RequestParam String employeeId,
            @RequestParam int year) {
        return service.getYearly(employeeId, year);
    }
}
