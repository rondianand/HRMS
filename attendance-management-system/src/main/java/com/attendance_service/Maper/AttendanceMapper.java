package com.attendance_service.Maper;

import org.springframework.stereotype.Component;

import com.attendance_service.DTOs.AttendanceResponseDTO;
import com.attendance_service.Entity.Attendance;

@Component
public class AttendanceMapper {

	public AttendanceResponseDTO toDto(Attendance attendance) {
		AttendanceResponseDTO dto = new AttendanceResponseDTO();
		dto.setId(attendance.getId());
		dto.setDate(attendance.getDate());
		
		dto.setTimeIn(attendance.getTimeIn());
		dto.setEmployeeId(attendance.getEmployeeId());
		dto.setTimeOut(attendance.getTimeOut());
		dto.setLocationName(attendance.getLocationName());
		dto.setStatus(attendance.getStatus());
		dto.setTotalHours(attendance.getTotalHours());
		return dto;
	}
}
