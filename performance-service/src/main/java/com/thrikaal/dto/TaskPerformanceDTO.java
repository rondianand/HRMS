package com.thrikaal.dto;

import lombok.Data;

@Data
public class TaskPerformanceDTO {
    private String employeeId;
    private int completedTasks;
    private int totalTasks;
    private double kpiPercentage;
    private double avgRating;
}
