package com.thrikaal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TaskPerformanceDTO {
    private String employeeId;
    private int completedTasks;
    private int totalTasks;
    private double kpiPercentage;
    private double avgRating; 
}