package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.LeaveAnalyticsResponse;

@FeignClient(name = "leave-management-system")
public interface LeaveClient {

	@GetMapping("/api/leave-analytics/monthly")
	public LeaveAnalyticsResponse monthly(@RequestParam String employeeId, @RequestParam int year,
			@RequestParam int month);
	
	@GetMapping("/api/leave-analytics/quarterly")
	public LeaveAnalyticsResponse quarterly(@RequestParam String employeeId, @RequestParam int year,
			@RequestParam int quarter);
	
	@GetMapping("/api/leave-analytics/yearly")
	public LeaveAnalyticsResponse yearly(@RequestParam String employeeId, @RequestParam int year);
}
