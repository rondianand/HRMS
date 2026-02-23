package com.thrikaal.service.impl;

import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.feign.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PerformanceService {

    private final EmployeeClient employeeClient;
    private final TaskClient taskClient;
    private final AttendanceClient attendanceClient;

    // ================= MAIN DASHBOARD =================

   public PerformanceDashboardDTO getFullDashboard(CurrentUser user) {

    String role = user.getRole();

    List<EmployeeDTO> allEmployees = employeeClient.findAll();

    // ROLE FILTER
    List<EmployeeDTO> filteredEmployees = filterEmployeesByRole(allEmployees, role);

    List<DepartmentPerformanceDTO> department =
            getDepartmentPerformance(filteredEmployees);

    List<EmployeePerformanceDTO> employees =
            getEmployeePerformanceList(filteredEmployees);

    List<TaskPerformanceDTO> top =
            getTopPerformers(filteredEmployees);

    List<TaskPerformanceDTO> low =
            getLowPerformers(filteredEmployees);

    return PerformanceDashboardDTO.builder()
            .departmentPerformance(department)
            .employeePerformance(employees)
            .topPerformers(top)
            .lowPerformers(low)
            .build();
}
   
   private List<EmployeeDTO> filterEmployeesByRole(List<EmployeeDTO> employees, String role) {

	    if ("ADMIN".equalsIgnoreCase(role)) {
	        return employees.stream()
	                .filter(emp -> "EMPLOYEE".equalsIgnoreCase(emp.getRole()))
	                .toList();
	    }

	    if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
	        return employees.stream()
	                .filter(emp ->
	                        "ADMIN".equalsIgnoreCase(emp.getRole()) ||
	                        "EMPLOYEE".equalsIgnoreCase(emp.getRole()))
	                .toList();
	    }

	    return List.of();
	}

    // ================= DEPARTMENT PERFORMANCE =================

    public List<DepartmentPerformanceDTO> getDepartmentPerformance(List<EmployeeDTO> employees) {

        var tasks = taskClient.getTaskPerformance();
        var attendance = attendanceClient.getAttendance();

        Map<String, String> empDeptMap = employees.stream()
                .collect(Collectors.toMap(
                        EmployeeDTO::getEmployeeId,
                        EmployeeDTO::getDepartment));

        Map<String, List<TaskPerformanceDTO>> taskByDept = tasks.stream()
                .filter(t -> empDeptMap.containsKey(t.getEmployeeId()))
                .collect(Collectors.groupingBy(
                        t -> empDeptMap.get(t.getEmployeeId())));

        Map<String, List<AttendanceDTO>> attendanceByDept = attendance.stream()
                .filter(a -> empDeptMap.containsKey(a.getEmployeeId()))
                .collect(Collectors.groupingBy(
                        a -> empDeptMap.get(a.getEmployeeId())));

        return employees.stream()
                .map(EmployeeDTO::getDepartment)
                .distinct()
                .map(dept -> {

                    List<TaskPerformanceDTO> taskList =
                            taskByDept.getOrDefault(dept, List.of());

                    List<AttendanceDTO> attList =
                            attendanceByDept.getOrDefault(dept, List.of());

                    double avgKpi = taskList.stream()
                            .mapToDouble(TaskPerformanceDTO::getKpiPercentage)
                            .average().orElse(0);

                    double avgAttendance = attList.stream()
                            .mapToDouble(AttendanceDTO::getAttendancePercentage)
                            .average().orElse(0);

                    double avgDeptRating = taskList.stream()
                            .mapToDouble(TaskPerformanceDTO::getAvgRating)
                            .average().orElse(0);

                    DepartmentPerformanceDTO dto =
                            new DepartmentPerformanceDTO();

                    dto.setDepartment(dept);
                    dto.setEmployees((int) employees.stream()
                            .filter(e -> e.getDepartment().equals(dept))
                            .count());
                    dto.setAvgKpi(avgKpi);
                    dto.setAttendance(avgAttendance);
                    dto.setTasks("180/200");
                    dto.setAvgRating(avgDeptRating);

                    return dto;
                })
                .toList();
    }

    // ================= EMPLOYEE PERFORMANCE =================

    public List<EmployeePerformanceDTO> getEmployeePerformanceList(
            List<EmployeeDTO> employees) {

        List<TaskPerformanceDTO> tasks =
                taskClient.getTaskPerformance();

        List<AttendanceDTO> attendanceList =
                attendanceClient.getAttendance();

        Map<String, TaskPerformanceDTO> taskMap =
                tasks.stream()
                        .collect(Collectors.toMap(
                                TaskPerformanceDTO::getEmployeeId,
                                t -> t,
                                (existing, replacement) -> existing));

        Map<String, AttendanceDTO> attendanceMap =
                attendanceList.stream()
                        .collect(Collectors.toMap(
                                AttendanceDTO::getEmployeeId,
                                a -> a,
                                (existing, replacement) -> existing));

        List<EmployeePerformanceDTO> resultList =
                new ArrayList<>();

        for (EmployeeDTO emp : employees) {

            TaskPerformanceDTO task =
                    taskMap.get(emp.getEmployeeId());

            AttendanceDTO att =
                    attendanceMap.get(emp.getEmployeeId());

            double kpi = task != null ?
                    task.getKpiPercentage() : 0;

            double rating = task != null ?
                    task.getAvgRating() : 0;

            double attendancePercentage = att != null ?
                    att.getAttendancePercentage() : 0;

            String status;

            if (kpi >= 85 && rating >= 4.5) {
                status = "exceeding";
            } else if (kpi >= 70) {
                status = "meeting";
            } else {
                status = "poor";
            }

            EmployeePerformanceDTO dto =
                    EmployeePerformanceDTO.builder()
                            .employeeId(emp.getEmployeeId())
                            .employeeName(emp.getUsername())
                            .department(emp.getDepartment())
                            .kpiPercentage(kpi)
                            .attendancePercentage(attendancePercentage)
                            .avgRating(rating)
                            .status(status)
                            .build();
            
            

            resultList.add(dto);
        }

        return resultList;
    }

    // ================= TOP & LOW PERFORMERS =================

    public List<TaskPerformanceDTO> getTopPerformers(List<EmployeeDTO> allowedEmployees) {

        List<TaskPerformanceDTO> topPerformers = taskClient.getTopPerformers();

        Set<String> allowedIds = allowedEmployees.stream()
                .map(EmployeeDTO::getEmployeeId)
                .collect(Collectors.toSet());

        return topPerformers.stream()
                .filter(t -> allowedIds.contains(t.getEmployeeId()))
                .toList();
    }

    public List<TaskPerformanceDTO> getLowPerformers(List<EmployeeDTO> allowedEmployees) {

        List<TaskPerformanceDTO> lowPerformers = taskClient.getLowPerformers();

        Set<String> allowedIds = allowedEmployees.stream()
                .map(EmployeeDTO::getEmployeeId)
                .collect(Collectors.toSet());

        return lowPerformers.stream()
                .filter(t -> allowedIds.contains(t.getEmployeeId()))
                .toList();
    }
}