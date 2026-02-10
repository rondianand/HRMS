package com.examployee_hub.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.examployee_hub.DTO.EmployeeHubResponse;
import com.examployee_hub.DTO.LeaveBalanceDTO;
import com.examployee_hub.DTO.AttendanceResponse;
import com.examployee_hub.DTO.AuditRequest;
import com.examployee_hub.DTO.AttendanceDetailDTO;
import com.examployee_hub.DTO.UserStatusDTO;
import com.examployee_hub.feignclients.AttendanceClient;
import com.examployee_hub.feignclients.AuditFeignClient;
import com.examployee_hub.feignclients.LeaveBalanceClient;
import com.examployee_hub.feignclients.UserClient;
import com.examployee_hub.securityconfig.CurrentUser;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeHubService {

    private final AttendanceClient attendanceClient;
    private final LeaveBalanceClient leaveServiceClient;
    private final UserClient userClient;
    private final AuditFeignClient auditFeignClient;

    public List<EmployeeHubResponse> getEmployeesForAdmin() {

        // 1️⃣ Fetch attendance info from attendance-service
        List<AttendanceResponse> attendanceList = attendanceClient.adminAttendance(null, null, null);

        // 2️⃣ Fetch leave balances from leave-service
        List<LeaveBalanceDTO> leaveBalances = leaveServiceClient.getAllLeaveBalances();

        // 3️⃣ Map leave balances by employeeId
        Map<String, Integer> leaveMap = leaveBalances.stream()
                .collect(Collectors.toMap(LeaveBalanceDTO::getEmployeeId, LeaveBalanceDTO::getTotalLeaveBalance));

        // 4️⃣ Aggregate EmployeeHubResponse
        List<EmployeeHubResponse> employees = attendanceList.stream().map(att -> {
            EmployeeHubResponse emp = new EmployeeHubResponse();
            emp.setEmployeeId(att.getEmployeeId());
            emp.setUsername(att.getUsername());
            emp.setDepartment(att.getDepartment());
            emp.setEmail(att.getEmail());
            emp.setPhoneNumber(att.getPhoneNumber());
            emp.setDateOfJoining(att.getDateOfJoining());
            emp.setProfileImage(att.getProfileImage());
            emp.setCreatedByRole(att.getCreatedByRole());
            emp.setCreatedByName(att.getCreatedByName());
            emp.setUserType(att.getUserType());

            // Latest location
            String latestLocation = null;
            if (att.getAttendance() != null && !att.getAttendance().isEmpty()) {
                latestLocation = att.getAttendance().stream()
                        .max((a1, a2) -> a1.getDate().compareTo(a2.getDate()))
                        .map(AttendanceDetailDTO::getLocationName)
                        .orElse(null);
            }
            emp.setLocationName(latestLocation);

            // Leave balance
            emp.setTotalLeaveBalance(leaveMap.getOrDefault(att.getEmployeeId(), 0));

            // Active/termination status
            try {
                UserStatusDTO status = userClient.getEmployeeStatus(att.getEmployeeId());
                emp.setActive(status.isActive());
                emp.setTerminationReason(status.getTerminationReason());
                emp.setTerminatedAt(status.getTerminatedAt());
            } catch (Exception e) {
                emp.setActive(true);
            }

            return emp;
        }).collect(Collectors.toList());

        // 🧾 AUDIT: Admin fetched employees
        try {
            CurrentUser currentUser = CurrentUser.getCurrentUser();
            auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("INFO")
                            .user(currentUser.getEmployeeId())
                            .role(currentUser.getRole())
                            .action("FETCH_EMPLOYEES")
                            .message("Fetched all employees for admin")
                            .module("EMPLOYEE_HUB")
                            .entity("EmployeeHub")
                            .entityId(null)
                            .serviceName("employee-hub-service")
                            .details("{\"count\":" + employees.size() + "}")
                            .build()
            );
        } catch (Exception e) {
            // Fail silently
        }

        return employees;
    }
}
