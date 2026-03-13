package com.thrikaal.service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

import com.thrikaal.client.UserServiceClient;
import com.thrikaal.dto.EmployeeDTO;
import com.thrikaal.dto.EmployeeLeaveDTO;
import com.thrikaal.entity.LeaveRequest;
import com.thrikaal.repo.LeaveRequestRepository;
import com.thrikaal.SecurityConfig.CurrentUser;

@Service
@RequiredArgsConstructor
public class LeaveAdminService {

    private final UserServiceClient userServiceClient;
    private final LeaveRequestRepository leaveRequestRepository;

    /**
     * Fetches all pending leave requests and merges them with employee details.
     * Role Rules:
     * SUPER_ADMIN → see admin + employee leaves
     * ADMIN → see only employee leaves
     */
    public List<EmployeeLeaveDTO> getPendingEmployeeLeaveDetails(CurrentUser currentUser) {

        /** 1) Fetch employees safely */
        List<EmployeeDTO> employees = Optional.ofNullable(userServiceClient.getMyEmployees())
                .orElse(Collections.emptyList());

        /** 2) Map employees by employeeId */
        Map<String, EmployeeDTO> employeeMap = employees.stream()
                .collect(Collectors.toMap(EmployeeDTO::getEmployeeId, Function.identity(), (a, b) -> a));

        /** 3) Fetch pending leaves */
        List<LeaveRequest> pendingLeaves = leaveRequestRepository.findByStatusPendingSorted();

        /** 4) Role based filtering */
        if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole())) {

            pendingLeaves = pendingLeaves.stream()
                    .filter(leave -> {
                        EmployeeDTO emp = employeeMap.get(leave.getEmployeeId());

                        if (emp == null) {
                            return false;
                        }

                        return !"ADMIN".equalsIgnoreCase(emp.getRole().getName());
                    })
                    .collect(Collectors.toList());
        }

        /** 5) Convert to DTO and sort */
        return pendingLeaves.stream()
                .map(leave -> mapToEmployeeLeaveDTO(leave, employeeMap))
                .sorted(Comparator
                        .comparing(EmployeeLeaveDTO::getStartDate,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .collect(Collectors.toList());
    }

    /**
     * Fetch leave requests that are NOT pending
     * (Approved / Rejected etc)
     * 
     * Role Rules:
     * SUPER_ADMIN → see admin + employee leaves
     * ADMIN → see only employee leaves
     */
    public List<EmployeeLeaveDTO> getNonPendingEmployeeLeaveDetails(CurrentUser currentUser) {

        /** 1) Fetch employees safely */
        List<EmployeeDTO> employees = Optional.ofNullable(userServiceClient.getMyEmployees())
                .orElse(Collections.emptyList());

        /** 2) Map employees */
        Map<String, EmployeeDTO> employeeMap = employees.stream()
                .collect(Collectors.toMap(EmployeeDTO::getEmployeeId, Function.identity(), (a, b) -> a));

        /** 3) Fetch non pending leaves */
        List<LeaveRequest> nonPendingLeaves = leaveRequestRepository.findByStatusNotPendingSorted();

        /** 4) Role based filtering */
        if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole())) {

            nonPendingLeaves = nonPendingLeaves.stream()
                    .filter(leave -> {
                        EmployeeDTO emp = employeeMap.get(leave.getEmployeeId());

                        if (emp == null) {
                            return false;
                        }

                        return !"ADMIN".equalsIgnoreCase(emp.getRole().getName());
                    })
                    .collect(Collectors.toList());
        }

        /** 5) Convert to DTO and sort */
        return nonPendingLeaves.stream()
                .map(leave -> mapToEmployeeLeaveDTO(leave, employeeMap))
                .sorted(Comparator
                        .comparing(EmployeeLeaveDTO::getStartDate,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .collect(Collectors.toList());
    }

    /**
     * Maps LeaveRequest + Employee data into EmployeeLeaveDTO
     */
    private EmployeeLeaveDTO mapToEmployeeLeaveDTO(
            LeaveRequest leave,
            Map<String, EmployeeDTO> employeeMap) {

        EmployeeLeaveDTO dto = new EmployeeLeaveDTO();

        /** Leave data */
        dto.setEmployeeId(leave.getEmployeeId());
        dto.setLeaveId(leave.getLeaveId());
        dto.setCategory(leave.getCategory());
        dto.setStartDate(leave.getStartDate());
        dto.setEndDate(leave.getEndDate());
        dto.setStatus(leave.getStatus());
        dto.setDuration(leave.getDuration());
        dto.setReason(leave.getReason());
        dto.setAppliedDate(leave.getAppliedDate());

        /** Employee data */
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