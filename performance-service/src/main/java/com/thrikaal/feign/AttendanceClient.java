package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.AttendanceAnayticsResponse;
import com.thrikaal.dto.AttendanceDTO;
import com.thrikaal.dto.LeaveAnalyticsResponse;

@FeignClient(name = "attendance-service")
public interface AttendanceClient {
	@GetMapping("/api/employee_attend/percentage")
	List<AttendanceDTO> getAttendance();

	@GetMapping("/api/attendance-analytics/monthly")

	public AttendanceAnayticsResponse monthly(

			@RequestParam String employeeId,

			@RequestParam int year,

			@RequestParam int month);

	@GetMapping("/api/attendance-analytics/quarterly")

	public AttendanceAnayticsResponse quarterly(

			@RequestParam String employeeId,

			@RequestParam int year,

			@RequestParam int quarter);

	@GetMapping("/api/attendance-analytics/yearly")

	public AttendanceAnayticsResponse yearly(

			@RequestParam String employeeId,

			@RequestParam int year);

}