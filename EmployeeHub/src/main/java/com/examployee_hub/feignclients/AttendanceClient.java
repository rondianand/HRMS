package com.examployee_hub.feignclients;

import java.time.LocalDate;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.examployee_hub.DTO.AttendanceResponse;




@FeignClient(name = "attendance-service")
public interface AttendanceClient {

    @GetMapping("api/employee_attend/admin/attendance")
    List<AttendanceResponse> adminAttendance(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) String status
    );
}
