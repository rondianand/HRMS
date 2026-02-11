
package com.thrikaal.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.SecurityConfig.FeignAuthInterceptor;
import com.thrikaal.dto.EmployeeDTO;

@FeignClient(name = "user-service",configuration = FeignAuthInterceptor.class) 
public interface UserServiceClient {
    @GetMapping("/api/users/admin/employees")  // This should return a list of all employeeIds and their DOJ
    List<EmployeeDTO> getMyEmployees();
}
