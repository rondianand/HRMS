package com.thrikaal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmployeePerformanceDTO {

    private String employeeId;
    private String employeeName;
    private String department;

    private double kpiPercentage;
    private double attendancePercentage;
    private double avgRating;

    private String status;   // exceeding / meeting / poor
}
