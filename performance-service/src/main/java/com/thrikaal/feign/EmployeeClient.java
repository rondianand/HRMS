package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.dto.EmployeeDTO;

@FeignClient(name = "user-service",
configuration = com.thrikaal.config.FeignAuthInterceptor.class)
public interface EmployeeClient {
    @GetMapping("/api/users/employees")
    List<EmployeeDTO> findAll();
}
