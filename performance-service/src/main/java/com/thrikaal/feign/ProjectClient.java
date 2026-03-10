package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.ProjectAnalyticsResponse;

@FeignClient(name = "project-management-system")
public interface ProjectClient {


	@GetMapping("/api/project-analytics/monthly")

	public ProjectAnalyticsResponse monthly(

			@RequestParam String employeeId,

			@RequestParam int year,

			@RequestParam int month);

	@GetMapping("/api/project-analytics/quarterly")

	public ProjectAnalyticsResponse quarterly(

			@RequestParam String employeeId,

			@RequestParam int year,

			@RequestParam int quarter);

	@GetMapping("/api/project-analytics/yearly")

	public ProjectAnalyticsResponse yearly(

			@RequestParam String employeeId,

			@RequestParam int year);

}