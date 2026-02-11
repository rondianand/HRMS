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

    /**
     * Fetches all pending leave requests and merges them with employee details.
     * The result is sorted by the latest leave requests first.
     * 
     * @return List of EmployeeLeaveDTO with employee and leave details.
     */
    public List<EmployeeLeaveDTO> getPendingEmployeeLeaveDetails() {

        // 1) Fetch employees safely (ensure not null)
        List<EmployeeDTO> employees = Optional.ofNullable(userServiceClient.getMyEmployees())
                .orElse(Collections.emptyList());

        // 2) Map employees by employeeId (duplicate-safe)
        Map<String, EmployeeDTO> employeeMap = employees.stream()
                .collect(Collectors.toMap(EmployeeDTO::getEmployeeId, Function.identity(), (a, b) -> a));

        // 3) Fetch ONLY pending leave requests
        List<LeaveRequest> pendingLeaves = leaveRequestRepository.findByStatus(PENDING);

        // 4) Combine leave data and employee data into DTO, sort by latest first
        return pendingLeaves.stream()
                .map(leave -> mapToEmployeeLeaveDTO(leave, employeeMap))
                .sorted(Comparator
                        .comparing(EmployeeLeaveDTO::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .collect(Collectors.toList());
    }
    
    /**
     * Fetches leave requests that are NOT in "Pending" status.
     * This method fetches leave requests that are approved, rejected, etc.
     * 
     * @return List of EmployeeLeaveDTO with employee and leave details.
     */
    public List<EmployeeLeaveDTO> getNonPendingEmployeeLeaveDetails() {

        // 1) Fetch employees safely (ensure not null)
        List<EmployeeDTO> employees = Optional.ofNullable(userServiceClient.getMyEmployees())
                .orElse(Collections.emptyList());

        // 2) Map employees by employeeId (duplicate-safe)
        Map<String, EmployeeDTO> employeeMap = employees.stream()
                .collect(Collectors.toMap(EmployeeDTO::getEmployeeId, Function.identity(), (a, b) -> a));

        // 3) Fetch leave requests that are not pending (using not equal to "PENDING")
        List<LeaveRequest> nonPendingLeaves = leaveRequestRepository.findByStatusNot(PENDING);

        // 4) Combine leave data and employee data into DTO, sort by latest first
        return nonPendingLeaves.stream()
                .map(leave -> mapToEmployeeLeaveDTO(leave, employeeMap))
                .sorted(Comparator
                        .comparing(EmployeeLeaveDTO::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .collect(Collectors.toList());
    }


    /**
     * Maps the LeaveRequest and Employee data to an EmployeeLeaveDTO.
     * 
     * @param leave LeaveRequest entity.
     * @param employeeMap A map of employeeId to EmployeeDTO.
     * @return Mapped EmployeeLeaveDTO.
     */
    private EmployeeLeaveDTO mapToEmployeeLeaveDTO(LeaveRequest leave, Map<String, EmployeeDTO> employeeMap) {

        EmployeeLeaveDTO dto = new EmployeeLeaveDTO();

        // Map leave data
        dto.setEmployeeId(leave.getEmployeeId());
        dto.setLeaveId(leave.getLeaveId());
        dto.setCategory(leave.getCategory());
        dto.setStartDate(leave.getStartDate());
        dto.setEndDate(leave.getEndDate());
        dto.setStatus(leave.getStatus());
        dto.setDuration(leave.getDuration());
        dto.setReason(leave.getReason());  // Fixed mapping for reason field

        // Map employee data from the map (based on employeeId)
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
