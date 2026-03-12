package com.thrikaal.service.impl;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.entity.PerformanceReview;
import com.thrikaal.exceptions.PerformanceServiceException;
import com.thrikaal.feign.*;
import com.thrikaal.repo.PerformanceReviewRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * PerformanceService
 *
 * Core analytics service responsible for aggregating employee, task, and
 * attendance data into a unified performance dashboard.
 *
 * Architecture Overview:
 * --------------------------------------------------------- This service acts
 * as an Aggregation Layer in a microservices architecture. It collects data
 * from:
 *
 * - Employee Service (EmployeeClient) - Task Service (TaskClient) - Attendance
 * Service (AttendanceClient)
 *
 * Responsibilities: ---------------------------------------------------------
 * 1. Role-based employee filtering 2. Department-level performance analytics 3.
 * Individual employee performance computation 4. KPI and rating-based
 * performance classification 5. Top and low performer identification
 *
 * Design Pattern: --------------------------------------------------------- API
 * Composition / Aggregator Pattern
 *
 * This service does not persist data. It dynamically computes metrics in
 * real-time.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PerformanceService {

	private final AuditFeignClient auditFeignClient;
	private final EmployeeClient employeeClient;
	private final TaskClient taskClient;
	private final AttendanceClient attendanceClient;
	private final PerformanceReviewRepository repository;
	private final LeaveClient leaveClient;
	private final ProjectClient projectClient;

	// ================= MAIN DASHBOARD =================

	/**
	 * Generates complete performance dashboard for the logged-in user.
	 *
	 * Workflow: --------------------------------------------------------- 1.
	 * Determine user role (ADMIN / SUPER_ADMIN) 2. Fetch all employees 3. Apply
	 * role-based filtering 4. Compute: - Department performance - Individual
	 * employee performance - Top performers - Low performers
	 *
	 * Role Visibility Rules:
	 * --------------------------------------------------------- ADMIN → Can view
	 * EMPLOYEE performance only SUPER_ADMIN → Can view ADMIN + EMPLOYEE performance
	 *
	 * @param user Authenticated user context
	 * @return Aggregated PerformanceDashboardDTO
	 */
	// ================= MAIN DASHBOARD =================
	public PerformanceDashboardDTO getFullDashboard(CurrentUser user) {
		try {
			String role = user.getRole();
			List<EmployeeDTO> allEmployees = employeeClient.findAll();
			List<EmployeeDTO> filteredEmployees = filterEmployeesByRole(allEmployees, role);

			List<DepartmentPerformanceDTO> department = getDepartmentPerformance(filteredEmployees);
			List<EmployeePerformanceDTO> employees = getEmployeePerformanceList(filteredEmployees);
			List<TaskPerformanceDTO> top = getTopPerformers(filteredEmployees);
			List<TaskPerformanceDTO> low = getLowPerformers(filteredEmployees);

			return PerformanceDashboardDTO.builder().departmentPerformance(department).employeePerformance(employees)
					.topPerformers(top).lowPerformers(low).build();
		} catch (Exception ex) {
			log.error("Error generating full dashboard", ex);
			throw new PerformanceServiceException("Failed to generate performance dashboard", ex);
		}
	}

	/**
	 * Filters employees based on requesting user's role.
	 *
	 * Business Rules: ---------------------------------------------------------
	 * ADMIN → View only EMPLOYEEs SUPER_ADMIN → View ADMIN + EMPLOYEE Others → No
	 * access
	 *
	 * Ensures data access control at service layer.
	 */
	// ================= EMPLOYEE FILTER =================
	private List<EmployeeDTO> filterEmployeesByRole(List<EmployeeDTO> employees, String role) {
		try {
			if ("ADMIN".equalsIgnoreCase(role)) {
				return employees.stream().filter(emp -> "EMPLOYEE".equalsIgnoreCase(emp.getRole().getName())).toList();
			}
			if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
				return employees.stream().filter(emp -> "ADMIN".equalsIgnoreCase(emp.getRole().getName())
						|| "EMPLOYEE".equalsIgnoreCase(emp.getRole().getName())).toList();
			}
			return List.of();
		} catch (Exception ex) {
			log.error("Error filtering employees by role: {}", role, ex);
			throw new PerformanceServiceException("Failed to filter employees by role: " + role, ex);
		}
	}

	// ================= DEPARTMENT PERFORMANCE =================

	/**
	 * Computes department-level performance metrics.
	 *
	 * Aggregates: --------------------------------------------------------- -
	 * Average KPI percentage - Average attendance percentage - Average task rating
	 * - Employee count per department
	 *
	 * Data Sources: --------------------------------------------------------- Task
	 * Service → KPI & Rating Attendance Service → Attendance %
	 *
	 * Processing Strategy:
	 * --------------------------------------------------------- 1. Map employees to
	 * departments 2. Group task data by department 3. Group attendance data by
	 * department 4. Compute averages safely (default = 0)
	 *
	 * @param employees Filtered employee list
	 * @return Department-wise performance summary
	 */
	public List<DepartmentPerformanceDTO> getDepartmentPerformance(List<EmployeeDTO> employees) {

		var tasks = taskClient.getTaskPerformance();
		var attendance = attendanceClient.getAttendance();

		// Map employeeId → department for grouping efficiency
		Map<String, String> empDeptMap = employees.stream()
				.collect(Collectors.toMap(EmployeeDTO::getEmployeeId, EmployeeDTO::getDepartment));

		Map<String, List<TaskPerformanceDTO>> taskByDept = tasks.stream()
				.filter(t -> empDeptMap.containsKey(t.getEmployeeId()))
				.collect(Collectors.groupingBy(t -> empDeptMap.get(t.getEmployeeId())));

		Map<String, List<AttendanceDTO>> attendanceByDept = attendance.stream()
				.filter(a -> empDeptMap.containsKey(a.getEmployeeId()))
				.collect(Collectors.groupingBy(a -> empDeptMap.get(a.getEmployeeId())));

		return employees.stream().map(EmployeeDTO::getDepartment).distinct().map(dept -> {

			List<TaskPerformanceDTO> taskList = taskByDept.getOrDefault(dept, List.of());

			List<AttendanceDTO> attList = attendanceByDept.getOrDefault(dept, List.of());

			double avgKpi = taskList.stream().mapToDouble(TaskPerformanceDTO::getKpiPercentage).average().orElse(0);

			double avgAttendance = attList.stream().mapToDouble(AttendanceDTO::getAttendancePercentage).average()
					.orElse(0);

			double avgDeptRating = taskList.stream().mapToDouble(TaskPerformanceDTO::getAvgRating).average().orElse(0);

			DepartmentPerformanceDTO dto = new DepartmentPerformanceDTO();

			dto.setDepartment(dept);
			dto.setEmployees((int) employees.stream().filter(e -> e.getDepartment().equals(dept)).count());
			dto.setAvgKpi(avgKpi);
			dto.setAttendance(avgAttendance);
			dto.setTasks("180/200");
			dto.setAvgRating(avgDeptRating);

			return dto;
		}).toList();
	}

	// ================= EMPLOYEE PERFORMANCE =================
	/**
	 * Computes performance metrics for each employee.
	 *
	 * Metrics: --------------------------------------------------------- - KPI
	 * percentage - Average task rating - Attendance percentage - Derived
	 * performance status
	 *
	 * Performance Status Logic:
	 * --------------------------------------------------------- Exceeding → KPI ≥
	 * 85 AND Rating ≥ 4.5 Meeting → KPI ≥ 70 Poor → KPI < 70
	 *
	 * Uses in-memory join strategy between: - Task performance data - Attendance
	 * data - Employee master data
	 *
	 * @param employees Filtered employee list
	 * @return List of EmployeePerformanceDTO
	 */
	public List<EmployeePerformanceDTO> getEmployeePerformanceList(List<EmployeeDTO> employees) {

		List<TaskPerformanceDTO> tasks = taskClient.getTaskPerformance();

		List<AttendanceDTO> attendanceList = attendanceClient.getAttendance();

		Map<String, TaskPerformanceDTO> taskMap = tasks.stream().collect(
				Collectors.toMap(TaskPerformanceDTO::getEmployeeId, t -> t, (existing, replacement) -> existing));

		Map<String, AttendanceDTO> attendanceMap = attendanceList.stream()
				.collect(Collectors.toMap(AttendanceDTO::getEmployeeId, a -> a, (existing, replacement) -> existing));

		List<EmployeePerformanceDTO> resultList = new ArrayList<>();

		for (EmployeeDTO emp : employees) {

			TaskPerformanceDTO task = taskMap.get(emp.getEmployeeId());

			AttendanceDTO att = attendanceMap.get(emp.getEmployeeId());

			double kpi = task != null ? task.getKpiPercentage() : 0;

			double rating = task != null ? task.getAvgRating() : 0;

			double attendancePercentage = att != null ? att.getAttendancePercentage() : 0;

			// Derive performance classification based on KPI & rating thresholds
			String status;

			if (kpi >= 85 && rating >= 4.5) {
				status = "exceeding";
			} else if (kpi >= 70) {
				status = "meeting";
			} else {
				status = "poor";
			}

			EmployeePerformanceDTO dto = EmployeePerformanceDTO.builder().employeeId(emp.getEmployeeId())
					.employeeName(emp.getUsername()).department(emp.getDepartment()).kpiPercentage(kpi)
					.attendancePercentage(attendancePercentage).avgRating(rating).status(status).build();

			resultList.add(dto);
		}

		return resultList;
	}

	// ================= TOP & LOW PERFORMERS =================
	/**
	 * Retrieves top-performing employees.
	 *
	 * Workflow: --------------------------------------------------------- 1. Fetch
	 * top performers from Task Service 2. Apply role-based filtering 3. Return only
	 * allowed employees
	 *
	 * Ensures role-based visibility control.
	 */
	public List<TaskPerformanceDTO> getTopPerformers(List<EmployeeDTO> allowedEmployees) {

		List<TaskPerformanceDTO> topPerformers = taskClient.getTopPerformers();

		Set<String> allowedIds = allowedEmployees.stream().map(EmployeeDTO::getEmployeeId).collect(Collectors.toSet());

		return topPerformers.stream().filter(t -> allowedIds.contains(t.getEmployeeId())).toList();
	}

	/**
	 * Retrieves low-performing employees.
	 *
	 * Workflow: --------------------------------------------------------- 1. Fetch
	 * low performers from Task Service 2. Filter by allowed employee list
	 *
	 * Used for performance monitoring and intervention planning.
	 */
	public List<TaskPerformanceDTO> getLowPerformers(List<EmployeeDTO> allowedEmployees) {

		List<TaskPerformanceDTO> lowPerformers = taskClient.getLowPerformers();

		Set<String> allowedIds = allowedEmployees.stream().map(EmployeeDTO::getEmployeeId).collect(Collectors.toSet());

		return lowPerformers.stream().filter(t -> allowedIds.contains(t.getEmployeeId())).toList();
	}

//	public void createReview(String createdBy, PerformanceReviewRequestDTO request) {
//
//		PerformanceReview review = PerformanceReview.builder().feedback(request.getFeedback())
//				.employeeName(request.getEmployeeName())
//				.strengths(request.getStrengths()).areasOfImprovement(request.getAreasOfImprovement())
//				.periodType(request.getPeriodType()).rating(request.getRating()).period(request.getPeriod())
//				.employeeId(request.getEmployeeId()).createdBy(createdBy).createdAt(LocalDateTime.now()).build();
//
//		repository.save(review);
//	}

	
	public void createReview(String createdBy, PerformanceReviewRequestDTO request) {

	    PerformanceReview review = PerformanceReview.builder()
	            .feedback(request.getFeedback())
	            .employeeName(request.getEmployeeName())
	            .strengths(request.getStrengths())
	            .areasOfImprovement(request.getAreasOfImprovement())
	            .periodType(request.getPeriodType())
	            .rating(request.getRating())
	            .period(request.getPeriod())
	            .employeeId(request.getEmployeeId())
	            .createdBy(createdBy)
	            .createdAt(LocalDateTime.now())
	            .build();

	    PerformanceReview saved = repository.save(review);

	    // ✅ Audit Log
	    try {
	        CurrentUser user = CurrentUser.getCurrentUser();

	        auditFeignClient.logAudit(
	                AuditRequest.builder()
	                        .level("INFO")
	                        .user(user.getEmployeeId())
	                        .role(user.getRole())
	                        .action("CREATE_REVIEW")
	                        .message("Performance review created for employee " + request.getEmployeeId())
	                        .module("PERFORMANCE")
	                        .entity("PerformanceReview")
	                        .entityId(String.valueOf(saved.getId()))
	                        .ipAddress("N/A")
	                        .serviceName("PERFORMANCE_SERVICE")
	                        .details("Rating: " + request.getRating() + ", Period: " + request.getPeriod())
	                        .build()
	        );

	    } catch (Exception e) {
	        log.warn("Audit logging failed: {}", e.getMessage());
	    }
	}
	public List<PerformanceReviewResponseDTO> getAllReviews() {
		return repository.findAll().stream().map(this::mapToResponse).toList().reversed();
	}

	public List<PerformanceReviewResponseDTO> getMyReviews(String employeeId) {

		return repository.findByEmployeeId(employeeId).stream().map(this::mapToResponse).toList().reversed();
	}

	private PerformanceReviewResponseDTO mapToResponse(PerformanceReview review) {

		return PerformanceReviewResponseDTO.builder().id(review.getId()).feedback(review.getFeedback())
				.employeeName(review.getEmployeeName())
				.strengths(review.getStrengths()).areasOfImprovement(review.getAreasOfImprovement())
				.periodType(review.getPeriodType()).rating(review.getRating()).period(review.getPeriod())
				.createdBy(review.getCreatedBy()).employeeId(review.getEmployeeId()).createdAt(review.getCreatedAt())
				.build();
	}

	// ================= PERFORMANCE PERCENTAGE =================
	public PerformancePercentageDTO getPerformancePercentage(String employeeId, String role, String periodType,
			Integer year, Integer month, Integer quarter) {

		try {
			if (employeeId == null || role == null || periodType == null || year == null) {
				throw new IllegalArgumentException("Missing required parameters");
			}

			String pt = periodType.toLowerCase();

			TaskAnalyticsResponse taskRes = null;
			LeaveAnalyticsResponse leaveRes = null;
			AttendanceAnayticsResponse attendanceRes = null;
			ProjectAnalyticsResponse projectRes = null;

			if ("ADMIN".equalsIgnoreCase(role) || "EMPLOYEE".equalsIgnoreCase(role)) {
				switch (pt) {
				case "monthly":
					taskRes = taskClient.monthly(employeeId, year, month);
					attendanceRes = attendanceClient.monthly(employeeId, year, month);
					leaveRes = leaveClient.monthly(employeeId, year, month);
					break;
				case "quarterly":
					taskRes = taskClient.quarterly(employeeId, year, quarter);
					attendanceRes = attendanceClient.quarterly(employeeId, year, quarter);
					leaveRes = leaveClient.quarterly(employeeId, year, quarter);
					break;
				case "yearly":
					taskRes = taskClient.yearly(employeeId, year);
					attendanceRes = attendanceClient.yearly(employeeId, year);
					leaveRes = leaveClient.yearly(employeeId, year);
					break;
				default:
					throw new IllegalArgumentException("Invalid periodType. Use monthly, quarterly or yearly");
				}
				return PerformancePercentageDTO.builder().taskAnalyticsResponse(taskRes)
						.leaveAnalyticsResponse(leaveRes).attendanceAnayticsResponse(attendanceRes).build();
			}

			if ("SUPER_ADMIN".equalsIgnoreCase(role)) {
				switch (pt) {
				case "monthly":
					projectRes = projectClient.monthly(employeeId, year, month);
					attendanceRes = attendanceClient.monthly(employeeId, year, month);
					leaveRes = leaveClient.monthly(employeeId, year, month);
					break;
				case "quarterly":
					projectRes = projectClient.quarterly(employeeId, year, quarter);
					attendanceRes = attendanceClient.quarterly(employeeId, year, quarter);
					leaveRes = leaveClient.quarterly(employeeId, year, quarter);
					break;
				case "yearly":
					projectRes = projectClient.yearly(employeeId, year);
					attendanceRes = attendanceClient.yearly(employeeId, year);
					leaveRes = leaveClient.yearly(employeeId, year);
					break;
				default:
					throw new IllegalArgumentException("Invalid periodType. Use monthly, quarterly or yearly");
				}
				return PerformancePercentageDTO.builder().projectAnalyticsResponse(projectRes)
						.leaveAnalyticsResponse(leaveRes).attendanceAnayticsResponse(attendanceRes).build();
			}

			throw new IllegalArgumentException("Unsupported role: " + role);

		} catch (IllegalArgumentException ex) {
			log.warn("Invalid argument: {}", ex.getMessage());
			throw ex; // Will be handled by GlobalExceptionHandler as 400
		} catch (Exception ex) {
			log.error("Error computing performance percentage", ex);
			throw new PerformanceServiceException("Failed to compute performance percentage", ex);
		}
	}
}