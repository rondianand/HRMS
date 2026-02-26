package com.examployee_hub.feignclients;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import com.examployee_hub.DTO.UserResponse;
import com.examployee_hub.DTO.UserStatusDTO;

//@FeignClient(name = "user-service")
//public interface UserClient {
//
//	@PutMapping("/api/users/admin/terminate/{employeeId}")
//	void terminateEmployee(@PathVariable("employeeId") String employeeId,
//			@RequestParam(required = false) String reason);
//
//	@GetMapping("/api/users/admin/{employeeId}")
//	UserStatusDTO getEmployeeStatus(@PathVariable("employeeId") String employeeId);
//
//	@GetMapping("/api/users/admin/employees")
//	List<UserResponse> getAdminEmployeees();
//	
//	






@FeignClient(name = "user-service")
public interface UserClient {

    @PutMapping("/api/users/admin/terminate/{employeeId}")
    void terminateUser(
            @PathVariable("employeeId") String employeeId,
            @RequestParam(required = false) String reason,
            @RequestParam String terminatedBy);

    @GetMapping("/api/users/admin/{employeeId}")
  UserStatusDTO getEmployeeStatus(@PathVariable("employeeId") String employeeId);
    
    @GetMapping("/api/users/admin/{employeeId}")
    UserResponse getUserByEmployeeId(@PathVariable("employeeId") String employeeId);
	@PutMapping("/api/users/admin/terminate/{employeeId}")
	void terminateEmployee(@PathVariable String employeeId,
			@RequestParam(required = false) String reason);

	@GetMapping("/api/users/admin/{employeeId}")
	UserStatusDTO getEmployeeStatus(@PathVariable String employeeId);

    @GetMapping("/api/users/admin/employees")
    List<UserResponse> getAdminEmployeees();
}
