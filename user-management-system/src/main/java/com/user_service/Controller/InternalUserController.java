package com.user_service.Controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.user_service.DTO.DepartmentEmployeeCountDTO;
import com.user_service.DTO.TaskEmployeeDTO;
import com.user_service.DTO.UserResponseDTO;
import com.user_service.Entity.User;
import com.user_service.Repo.UserRepository;
import com.user_service.Service.UserService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class InternalUserController {

    private final UserRepository userRepository;
    private final UserService userService;

    @GetMapping("/internal/employees")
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
    
    /**
     * INTERNAL API
     * Used by other microservices (task-service, review-service, etc.)
     * via Feign Client
     */
    @GetMapping("/internal/{employeeId}")
    public TaskEmployeeDTO getEmployeeByEmployeeId(@PathVariable String employeeId) {

        User user = userRepository.findByEmployeeIdAndActiveTrue(employeeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Employee not found with employeeId: " + employeeId
                ));

        return mapToEmployeeDTO(user);
    }
    
    
    private TaskEmployeeDTO mapToEmployeeDTO(User user) {
    	TaskEmployeeDTO dto = new TaskEmployeeDTO();
        dto.setEmployeeId(user.getEmployeeId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setActive(user.isActive());
        dto.setDepartment(user.getDepartment());
        return dto;
    }
    
    
    @GetMapping("/internal/department/employee-count")
    public List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount() {
        return userService.getDepartmentWiseEmployeeCount();
    }

    
    
    

}
