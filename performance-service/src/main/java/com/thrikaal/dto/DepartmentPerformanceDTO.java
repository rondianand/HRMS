package com.thrikaal.dto;

import lombok.Data;

@Data
public class DepartmentPerformanceDTO {
    private String department;
    private int employees;
    private double avgKpi;
    private double attendance;
    private String tasks; // 180/200
    private double avgRating;
}
