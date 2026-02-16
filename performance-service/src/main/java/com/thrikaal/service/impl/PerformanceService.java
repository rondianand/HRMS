	package com.thrikaal.service.impl;
	
	import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
	import java.util.Map;
	import java.util.stream.Collectors;
	
	import org.springframework.stereotype.Service;
	
	import com.thrikaal.dto.AttendanceDTO;
	import com.thrikaal.dto.DepartmentPerformanceDTO;
	import com.thrikaal.dto.EmployeeDTO;
import com.thrikaal.dto.EmployeePerformanceDTO;
import com.thrikaal.dto.PerformanceDashboardDTO;
import com.thrikaal.dto.TaskPerformanceDTO;
	import com.thrikaal.feign.AttendanceClient;
	import com.thrikaal.feign.EmployeeClient;
	import com.thrikaal.feign.TaskClient;
	
	import lombok.RequiredArgsConstructor;
	
	@Service
	@RequiredArgsConstructor
	public class PerformanceService{
	
		
		 private final EmployeeClient employeeClient;
		    private final TaskClient taskClient;
		    private final AttendanceClient attendanceClient;
	
		  public List<DepartmentPerformanceDTO> getDepartmentPerformance() {
	
	    var employees = employeeClient.findAll();
	    var tasks = taskClient.getTaskPerformance();
	    var attendance = attendanceClient.getAttendance();
	
	    Map<String, String> empDeptMap = employees.stream()
	            .collect(Collectors.toMap(
	                    EmployeeDTO::getEmployeeId,
	                    EmployeeDTO::getDepartment
	            ));
	
	    Map<String, List<TaskPerformanceDTO>> taskByDept =
	            tasks.stream().collect(Collectors.groupingBy(
	                    t -> empDeptMap.get(t.getEmployeeId())
	            ));
	
	    Map<String, List<AttendanceDTO>> attendanceByDept =
	            attendance.stream().collect(Collectors.groupingBy(
	                    a -> empDeptMap.get(a.getEmployeeId())
	            ));
	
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
	                        .average()
	                        .orElse(0);
	
	                double avgAttendance = attList.stream()
	                        .mapToDouble(AttendanceDTO::getAttendancePercentage)
	                        .average()
	                        .orElse(0);
	                
	             // ⭐ NEW: Department Average Rating
	                double avgDeptRating = taskList.stream()
	                        .mapToDouble(TaskPerformanceDTO::getAvgRating)
	                        .average()
	                        .orElse(0);
	
	                DepartmentPerformanceDTO dto = new DepartmentPerformanceDTO();
	                dto.setDepartment(dept);
	                dto.setEmployees(
	                        (int) employees.stream()
	                                .filter(e -> e.getDepartment().equals(dept))
	                                .count()
	                );
	                dto.setAvgKpi(avgKpi);
	                dto.setAttendance(avgAttendance);
	                dto.setTasks("180/200");
	             // ⭐ SET RATING
	                dto.setAvgRating(avgDeptRating);
	
	                return dto;
	            })
	            .toList();
	}
		  
		 public List<EmployeePerformanceDTO> getEmployeePerformanceList() {

    List<EmployeeDTO> employees = employeeClient.findAll();
    List<TaskPerformanceDTO> tasks = taskClient.getTaskPerformance();
    List<AttendanceDTO> attendanceList = attendanceClient.getAttendance();

    // Create Task Map
    Map<String, TaskPerformanceDTO> taskMap = new HashMap<>();
    for (TaskPerformanceDTO task : tasks) {
        if (!taskMap.containsKey(task.getEmployeeId())) {
            taskMap.put(task.getEmployeeId(), task);
        }
    }

    // Create Attendance Map
    Map<String, AttendanceDTO> attendanceMap = new HashMap<>();
    for (AttendanceDTO att : attendanceList) {
        if (!attendanceMap.containsKey(att.getEmployeeId())) {
            attendanceMap.put(att.getEmployeeId(), att);
        }
    }

    List<EmployeePerformanceDTO> resultList = new ArrayList<>();

    // Loop employees
    for (EmployeeDTO emp : employees) {

        TaskPerformanceDTO task = taskMap.get(emp.getEmployeeId());
        AttendanceDTO att = attendanceMap.get(emp.getEmployeeId());

        double kpi = 0;
        double rating = 0;
        double attendancePercentage = 0;

        if (task != null) {
            kpi = task.getKpiPercentage();
            rating = task.getAvgRating();
        }

        if (att != null) {
            attendancePercentage = att.getAttendancePercentage();
        }

        // Status Logic
        String status;
        if (kpi >= 85 && rating >= 4.5) {
            status = "exceeding";
        } else if (kpi >= 70) {
            status = "meeting";
        } else {
            status = "poor";
        }

        EmployeePerformanceDTO dto = EmployeePerformanceDTO.builder()
                .employeeId(emp.getEmployeeId())
                .employeeName(emp.getEmployeeName())
                .department(emp.getDepartment())
                .kpiPercentage(kpi)
                .attendancePercentage(attendancePercentage)
                .avgRating(rating)
                .status(status)
                .build();

        resultList.add(dto);
    }

	public List<TaskPerformanceDTO> getTopPerformers() {
		return taskClient.getTopPerformers();
	}

	public List<TaskPerformanceDTO> getLowPerformers() {
		return taskClient.getLowPerformers();
	}

	public PerformanceDashboardDTO getFullDashboard() {

		List<DepartmentPerformanceDTO> department = getDepartmentPerformance();
		List<EmployeePerformanceDTO> employees = getEmployeePerformanceList();
		List<TaskPerformanceDTO> top = getTopPerformers();
		List<TaskPerformanceDTO> low = getLowPerformers();

		return PerformanceDashboardDTO.builder().departmentPerformance(department).employeePerformance(employees)
				.topPerformers(top).lowPerformers(low).build();
	}

}


	
	}
