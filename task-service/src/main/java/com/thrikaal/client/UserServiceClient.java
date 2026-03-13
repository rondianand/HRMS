package com.thrikaal.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;

import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.RequestParam;


import com.thrikaal.dto.UserDTO;
import com.thrikaal.securityconfig.FeignAuthInterceptor;

@FeignClient(name = "user-service",configuration = FeignAuthInterceptor.class)
public interface UserServiceClient {

	@GetMapping("/api/users/by-department")
	 public List<UserDTO> getEmployeesByDepartment(
	         @RequestParam String department);
	
	@GetMapping("/api/users/by-employee")
	 public UserDTO getEmployeeByEmployeeId(
	         @RequestParam String employeeId);
}