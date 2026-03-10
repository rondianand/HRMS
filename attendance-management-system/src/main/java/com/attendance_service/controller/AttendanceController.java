package com.attendance_service.controller;

import com.attendance_service.DTOs.AdminEmployeeAttendanceDTO;
import com.attendance_service.DTOs.AttendanceCheckInRequestDTO;
import com.attendance_service.DTOs.AttendanceDTO;
import com.attendance_service.DTOs.AttendanceResponseDTO;
import com.attendance_service.SecurityConfig.CurrentUser;
import com.attendance_service.Service.AttendanceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/employee_attend")
@RequiredArgsConstructor
@Slf4j
public class AttendanceController {

	private final AttendanceService attendanceService;

	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	@PostMapping("/check-in")
	public AttendanceResponseDTO checkIn(@RequestBody AttendanceCheckInRequestDTO request) {

		CurrentUser user = currentUser();
		System.out.println(
				"Current User: " + user.getEmployeeId() + ", " + user.getEmail() + ", " + user.getDepartment());

		log.info("[CONTROLLER] /check-in called by employeeId={}, email={}", currentUser().getEmployeeId(),
				currentUser().getEmail());
		return attendanceService.checkIn(user.getEmployeeId(), user.getDepartment(), user.getEmail(), request);
	}

	@PostMapping("/check-out")
	public AttendanceResponseDTO checkOut() {
		return attendanceService.checkOut(currentUser().getEmployeeId(), false);
	}

	@GetMapping("/attendance")
	public List<AttendanceResponseDTO> myAttendance() {
		return attendanceService.getAllAttendance(currentUser().getEmployeeId());
	}

	@GetMapping("/attendance/monthly")
	public List<AttendanceResponseDTO> monthly(@RequestParam int month, @RequestParam int year) {

		return attendanceService.getMonthlyAttendance(currentUser().getEmployeeId(), month, year);
	}

	@GetMapping("/history")
	public List<AttendanceResponseDTO> history(@RequestParam String employeeId,
			@RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to,
			@RequestParam(defaultValue = "All") String status) {
		/** If dates are not provided, use last 30 days as default */
		if (from == null || to == null) {
			to = LocalDate.now();
			from = to.minusDays(30);
		}
		return attendanceService.getAttendanceBetweenDates(employeeId, from, to, status);
	}

	@GetMapping("/percentage")
	public List<AttendanceDTO> getAttendance() {
		return attendanceService.getAttendancePercentage();
	}

	@GetMapping("/admin/attendance")
	public List<AdminEmployeeAttendanceDTO> adminAttendance(@RequestParam(required = false) LocalDate from,
			@RequestParam(required = false) LocalDate to, @RequestParam(required = false) String status) {
		return attendanceService.getAttendanceForAdmin(from, to, status);
	}
	
//	@GetMapping("/auto-checkout")
//	public ResponseEntity<String> testAutoCheckout() {
//
//	    log.info("[CONTROLLER] Manual AUTO CHECKOUT triggered by admin {}",
//	            currentUser().getEmployeeId());
//
//	    try {
//
//	        attendanceService.autoCheckoutForgottenEmployees();
//
//	        return ResponseEntity
//	                .status(HttpStatus.OK)
//	                .body("Auto checkout executed successfully");
//
//	    } catch (Exception e) {
//
//	        log.error("Auto checkout failed", e);
//
//	        return ResponseEntity
//	                .status(HttpStatus.INTERNAL_SERVER_ERROR)
//	                .body("Auto checkout failed: " + e.getMessage());
//	    }
//	}
}