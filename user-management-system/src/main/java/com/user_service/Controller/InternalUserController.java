package com.user_service.Controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.user_service.DTO.UserResponseDTO;
import com.user_service.Repo.UserRepository;
import com.user_service.Service.UserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
@Slf4j
public class InternalUserController {

    private final UserRepository userRepository;
    private final UserService userService;

    @GetMapping("/employees")
    public List<UserResponseDTO> getEmployees(
            @RequestParam(required = false) List<String> employeeIds,
            @RequestParam(required = false) List<String> departments
    ) {
        return userService.getEmployees(employeeIds, departments);
    }
    
    @GetMapping("/exists/{employeeId}")
    public Boolean employeeExists(@PathVariable String employeeId
    		) {
		// Optional: log who is calling
	    log.info("employeeExists called by employeeId={}, roles={}");
		return userRepository.existsByEmployeeId(employeeId);
	}
}
