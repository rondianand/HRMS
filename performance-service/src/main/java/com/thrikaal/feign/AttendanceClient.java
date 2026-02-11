package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.dto.AttendanceDTO;

@FeignClient(name = "attendance-service")
public interface AttendanceClient {
    @GetMapping("/api/employee_attend/percentage")
    List<AttendanceDTO> getAttendance();
}

