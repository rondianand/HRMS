package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.TaskAnalyticsResponse;
import com.thrikaal.dto.TaskPerformanceDTO;

@FeignClient(name = "task-service")
public interface TaskClient {

	@GetMapping("/api/tasks/summary")
	List<TaskPerformanceDTO> getTaskPerformance();

	@GetMapping("/api/tasks/top-performers")
	List<TaskPerformanceDTO> getTopPerformers();

	@GetMapping("/api/tasks/low-performers")
	List<TaskPerformanceDTO> getLowPerformers();
	
	@GetMapping("/api/task-analytics/monthly")
    public TaskAnalyticsResponse monthly(
            @RequestParam String employeeId,
            @RequestParam int year,
            @RequestParam int month);
	
	 @GetMapping("/api/task-analytics/quarterly")
	    public TaskAnalyticsResponse quarterly(
	            @RequestParam String employeeId,
	            @RequestParam int year,
	            @RequestParam int quarter);
	 
	 @GetMapping("/api/task-analytics/yearly")
	    public TaskAnalyticsResponse yearly(
	            @RequestParam String employeeId,
	            @RequestParam int year);
	 
	 
}