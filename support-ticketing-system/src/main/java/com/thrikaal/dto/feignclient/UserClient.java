package com.thrikaal.dto.feignclient;

import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.UserResponse;

@FeignClient(name = "user-service")
public interface UserClient {

	@GetMapping("/api/users/admin/employees")
	List<UserResponse> getMyEmployees();
	
	@GetMapping("/api/users/by-role")
    List<UserResponse> getEmployeesByRole(@RequestParam("role") String role);
}
