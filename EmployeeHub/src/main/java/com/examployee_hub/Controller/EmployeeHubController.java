package com.examployee_hub.Controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.examployee_hub.DTO.EmployeeHubResponse;
import com.examployee_hub.feignclients.UserClient;
import com.examployee_hub.service.EmployeeHubService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin-hub")
@RequiredArgsConstructor
public class EmployeeHubController {
	
	
   private final UserClient userClient;
    private final EmployeeHubService employeeHubService;

    /**
     * GET /api/admin-hub/employees
     * Returns a list of all employees created by the admin,
     * including attendance, leave, and user status (active / terminated)
     */
    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeHubResponse>> getEmployeesForAdmin() {
        List<EmployeeHubResponse> employees = employeeHubService.getEmployeesForAdmin();
        return ResponseEntity.ok(employees);
    }
    
    @PutMapping("/terminate/{employeeId}")
    public String terminateEmployee(@PathVariable String employeeId,
                                    @RequestParam(required = false) String reason) {
        userClient.terminateEmployee(employeeId, reason);
        return "Employee terminated successfully";
    }

}
