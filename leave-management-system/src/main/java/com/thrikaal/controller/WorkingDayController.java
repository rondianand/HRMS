package com.thrikaal.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.WorkingDayRequestDTO;
import com.thrikaal.entity.MonthlyWorkingDays;
import com.thrikaal.service.MonthlyWorkingDayService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/working-days")
@RequiredArgsConstructor
public class WorkingDayController {

    private final MonthlyWorkingDayService service;

    @PostMapping
    public MonthlyWorkingDays save(@RequestBody WorkingDayRequestDTO request) {
        return service.save(request);
    }
    
    @GetMapping("/count")
    public long getWorkingDays(
            @RequestParam int year,
            @RequestParam int month) {
        return service.getWorkingDays(year, month);

    }
}