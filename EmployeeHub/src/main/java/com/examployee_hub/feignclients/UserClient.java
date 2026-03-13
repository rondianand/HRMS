package com.examployee_hub.feignclients;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.examployee_hub.DTO.UserResponse;
import com.examployee_hub.DTO.UserStatusDTO;



@FeignClient(name = "user-service")
public interface UserClient {

	@PutMapping("/api/users/admin/terminate/{employeeId}")
	void terminateUser(@PathVariable String employeeId, @RequestParam(required = false) String reason,
			@RequestParam String terminatedBy);

	@GetMapping("/api/users/admin/{employeeId}")
	UserStatusDTO getEmployeeStatus(@PathVariable String employeeId);

	@GetMapping("/api/users/admin/{employeeId}")
	UserResponse getUserByEmployeeId(@PathVariable String employeeId);

	@PutMapping("/api/users/admin/terminate/{employeeId}")
	void terminateEmployee(@PathVariable String employeeId, @RequestParam(required = false) String reason);

	@GetMapping("/api/users/admin/employees")
	List<UserResponse> getAdminEmployeees();
}
