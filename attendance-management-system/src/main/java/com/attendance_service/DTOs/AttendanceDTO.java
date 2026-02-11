package com.attendance_service.DTOs;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.Data;

import lombok.Data;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceDTO {
    private String employeeId;
    private double attendancePercentage;
}
