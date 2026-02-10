package com.thrikaal.service;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

import com.thrikaal.client.UserServiceClient;
import com.thrikaal.dto.EmployeeDTO;
import com.thrikaal.dto.EmployeeLeaveDTO;
import com.thrikaal.entity.LeaveRequest;
import com.thrikaal.repo.LeaveRequestRepository;

@Service
@RequiredArgsConstructor
public class LeaveAdminService {

    private final UserServiceClient userServiceClient;
    private final LeaveRequestRepository leaveRequestRepository;

    private static final String PENDING = "PENDING";

    public List<EmployeeLeaveDTO> getPendingEmployeeLeaveDetails() {

        // 1️) Fetch employees safely
        List<EmployeeDTO> employees = Optional
                .ofNullable(userServiceClient.getMyEmployees())
                .orElse(Collections.emptyList());

        // 2️) Map employees by employeeId (duplicate-safe)
        Map<String, EmployeeDTO> employeeMap = employees.stream()
                .collect(Collectors.toMap(
                        EmployeeDTO::getEmployeeId,
                        Function.identity(),
                        (a, b) -> a
                ));

        // 3️) Fetch ONLY pending leave requests
        List<LeaveRequest> pendingLeaves = leaveRequestRepository.findByStatus(PENDING);

        // 4️) Combine and sort for admin view
        return pendingLeaves.stream()
                .map(leave -> mapToEmployeeLeaveDTO(leave, employeeMap))
                .sorted(Comparator.comparing(
                        EmployeeLeaveDTO::getStartDate,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ).reversed())
                .collect(Collectors.toList());
    }

    private EmployeeLeaveDTO mapToEmployeeLeaveDTO(LeaveRequest leave, Map<String, EmployeeDTO> employeeMap) {

        EmployeeLeaveDTO dto = new EmployeeLeaveDTO();

        dto.setEmployeeId(leave.getEmployeeId());
        dto.setLeaveId(leave.getLeaveId());
        dto.setCategory(leave.getCategory());
        dto.setStartDate(leave.getStartDate());
        dto.setEndDate(leave.getEndDate());
        dto.setStatus(leave.getStatus());
        dto.setDuration(leave.getDuration());
        dto.setReason(dto.getReason());

        EmployeeDTO employee = employeeMap.get(leave.getEmployeeId());
        
        if (employee != null) {
        	dto.setFirstName(employee.getFirstName());
        	dto.setLastName(employee.getLastName());
        	dto.setDepartment(employee.getDepartment());
        	dto.setProfileImage(employee.getProfileImage());
        }

        return dto;
    }
}
