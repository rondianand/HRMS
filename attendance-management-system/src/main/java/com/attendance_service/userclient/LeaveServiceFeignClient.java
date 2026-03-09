package com.attendance_service.userclient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

//@FeignClient(name = "leave-service")
//public interface LeaveServiceFeignClient {
//
//    @GetMapping("/leave/working-days")
//    long getWorkingDays(
//            @RequestParam String startDate,
//            @RequestParam String endDate
//    );
//}

@FeignClient(name = "leave-management-system")
public interface LeaveServiceFeignClient {

    @GetMapping("/leave/working-days")
    long getWorkingDays(
            @RequestParam String startDate,
            @RequestParam String endDate
    );
}