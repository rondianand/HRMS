package com.thrikaal.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;


import com.thrikaal.dto.TaskEmployeeDTO;
import com.thrikaal.securityconfig.FeignAuthInterceptor;


@FeignClient(name = "user-service",configuration = FeignAuthInterceptor.class)
public interface UserServiceClient {

    @GetMapping("/api/users/internal/{employeeId}")
    TaskEmployeeDTO getEmployeeByEmployeeId(@PathVariable("employeeId") String employeeId);
}