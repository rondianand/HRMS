package com.attendance_service.controller;
 
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.bind.annotation.RestController;

import com.attendance_service.DTOs.AttendanceAnayticsResponse;
import com.attendance_service.Service.AttendanceService;

import lombok.RequiredArgsConstructor;
 
@RestController

@RequestMapping("/api/attendance-analytics")

@RequiredArgsConstructor

public class NewController {
 
	private final AttendanceService service;


	@GetMapping("/monthly")

    public AttendanceAnayticsResponse monthly(

            @RequestParam String employeeId,

            @RequestParam int year,

            @RequestParam int month) {

        return service.getMonthly(employeeId, year, month);

    }

    @GetMapping("/quarterly")

    public AttendanceAnayticsResponse quarterly(

            @RequestParam String employeeId,

            @RequestParam int year,

            @RequestParam int quarter) {

        return service.getQuarterly(employeeId, year, quarter);

    }

    @GetMapping("/yearly")

    public AttendanceAnayticsResponse yearly(

            @RequestParam String employeeId,

            @RequestParam int year) {

        return service.getYearly(employeeId, year);

    }

}

 