package com.thrikaal.feign;

import com.thrikaal.dto.UserDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "user-service")
public interface UserServiceClient {

    @GetMapping("/api/users/internal/employees")
    List<UserDTO> getEmployees(
            @RequestParam(required = false) List<String> employeeIds,
            @RequestParam(required = false) List<String> departments
    );
}
