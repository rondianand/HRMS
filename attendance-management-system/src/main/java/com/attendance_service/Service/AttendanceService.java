package com.attendance_service.Service;

import com.attendance_service.DTOs.AdminEmployeeAttendanceDTO;
import com.attendance_service.DTOs.AttendanceCheckInRequestDTO;
import com.attendance_service.DTOs.AttendanceDTO;
import com.attendance_service.DTOs.AttendanceResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

	AttendanceResponseDTO checkIn(String employeeId, String department, String email, AttendanceCheckInRequestDTO dto);

	AttendanceResponseDTO checkOut(String employeeId);

	List<AttendanceResponseDTO> getAllAttendance(String employeeId);

	List<AttendanceResponseDTO> getMonthlyAttendance(String employeeId, int month, int year);

	List<AttendanceResponseDTO> getAttendanceBetweenDates(String employeeId, LocalDate start, LocalDate end,
			String status);

	List<AdminEmployeeAttendanceDTO> getAttendanceForAdmin(LocalDate from, LocalDate to, String status);
	
	List<AttendanceDTO> getAttendancePercentage();
}
