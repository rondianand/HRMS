package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.UserDTO;

@FeignClient(name = "user-service")
public interface UserServiceClient {
	@GetMapping("/api/users/internal/employees")
	public List<UserDTO> getEmployees(@RequestParam(required = false) List<String> employeeIds,
			@RequestParam(required = false) List<String> departments);
}
