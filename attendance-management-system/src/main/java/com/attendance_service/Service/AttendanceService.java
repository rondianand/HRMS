package com.attendance_service.Service;

import com.attendance_service.DTOs.*;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {
	AttendanceResponseDTO checkIn(String employeeId, String department, String email, AttendanceCheckInRequestDTO dto);

	AttendanceResponseDTO checkOut(String employeeId,boolean autocheckout);

	List<AttendanceResponseDTO> getAllAttendance(String employeeId);

	List<AttendanceResponseDTO> getMonthlyAttendance(String employeeId, int month, int year);

	List<AttendanceResponseDTO> getAttendanceBetweenDates(String employeeId, LocalDate start, LocalDate end,
			String status);

	List<AdminEmployeeAttendanceDTO> getAttendanceForAdmin(LocalDate from, LocalDate to, String status);

	List<AttendanceDTO> getAttendancePercentage();

	
	// Analytics Methods
	AttendanceAnayticsResponse getMonthly(String employeeId, int year, int month);

	AttendanceAnayticsResponse getQuarterly(String employeeId, int year, int quarter);

	AttendanceAnayticsResponse getYearly(String employeeId, int year);
//	
//	//10-03-2026
//	void autoCheckoutForgottenEmployees();
}