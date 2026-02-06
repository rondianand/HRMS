package com.examployee_hub.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.examployee_hub.DTO.EmployeeHubResponse;
import com.examployee_hub.DTO.LeaveBalanceDTO;
import com.examployee_hub.DTO.AttendanceResponse;
import com.examployee_hub.DTO.AttendanceDetailDTO;
import com.examployee_hub.DTO.UserStatusDTO;
import com.examployee_hub.feignclients.AttendanceClient;
import com.examployee_hub.feignclients.LeaveBalanceClient;
import com.examployee_hub.feignclients.UserClient;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmployeeHubService {

    private final AttendanceClient attendanceClient;
    private final LeaveBalanceClient leaveServiceClient;
    private final UserClient userClient;  // ✅ Feign client to call user-service

    public List<EmployeeHubResponse> getEmployeesForAdmin() {

        // 1️⃣ Fetch attendance info from attendance-service
        List<AttendanceResponse> attendanceList = attendanceClient.adminAttendance(null, null, null);

        // 2️⃣ Fetch leave balances from leave-service
        List<LeaveBalanceDTO> leaveBalances = leaveServiceClient.getAllLeaveBalances();

        // 3️⃣ Map leave balances by employeeId for easy lookup
        Map<String, Integer> leaveMap = leaveBalances.stream()
                .collect(Collectors.toMap(LeaveBalanceDTO::getEmployeeId, LeaveBalanceDTO::getTotalLeaveBalance));

        // 4️⃣ Aggregate into EmployeeHubResponse
        return attendanceList.stream().map(att -> {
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

            // ✅ Safely pick latest location from attendance records
            String latestLocation = null;
            if (att.getAttendance() != null && !att.getAttendance().isEmpty()) {
                latestLocation = att.getAttendance().stream()
                        .max((a1, a2) -> a1.getDate().compareTo(a2.getDate()))
                        .map(AttendanceDetailDTO::getLocationName)
                        .orElse(null);
            }
            emp.setLocationName(latestLocation);

            // ✅ Set leave balance
            emp.setTotalLeaveBalance(leaveMap.getOrDefault(att.getEmployeeId(), 0));

            // ✅ Fetch active/termination status from user-service
            try {
                UserStatusDTO status = userClient.getEmployeeStatus(att.getEmployeeId());
                emp.setActive(status.isActive());
                emp.setTerminationReason(status.getTerminationReason());
                emp.setTerminatedAt(status.getTerminatedAt());
            } catch (Exception e) {
                // fallback: if user-service fails, assume active=true
                emp.setActive(true);
            }

            return emp;
        }).collect(Collectors.toList());
    }
}
