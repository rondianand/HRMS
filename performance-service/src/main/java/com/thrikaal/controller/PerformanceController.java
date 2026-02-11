
package com.thrikaal.controller;

import java.util.List;


import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.DepartmentPerformanceDTO;
import com.thrikaal.dto.EmployeePerformanceDTO;
import com.thrikaal.service.impl.PerformanceService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;




@RestController
@RequestMapping("/api/performance")
@RequiredArgsConstructor
@Slf4j
public class PerformanceController {

	
    private final PerformanceService service;

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/department-wise")
    public List<DepartmentPerformanceDTO> getPerformance(@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return service.getDepartmentPerformance();
    }
    
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/employees")
    public List<EmployeePerformanceDTO> getEmployeePerformanceList(@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return service.getEmployeePerformanceList();
    }

    
    
    private void validateAuth(CurrentUser user) {
        if (user == null || user.getEmployeeId() == null) {
            log.error("Unauthorized access attempt");
            throw new RuntimeException("Authentication required");
        }
    }
    
    
}
