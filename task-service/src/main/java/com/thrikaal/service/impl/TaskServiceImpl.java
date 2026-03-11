package com.thrikaal.service.impl;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.client.UserServiceClient;
import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.dto.AddTaskReviewRequestDTO;
import com.thrikaal.dto.AssignedEmployeeDTO;
import com.thrikaal.dto.CreateTaskRequestDTO;
import com.thrikaal.dto.NotificationDto;

import com.thrikaal.dto.SelfTaskDTO;
import com.thrikaal.dto.TaskPerformanceDTO;
import com.thrikaal.dto.TaskResponseDTO;
import com.thrikaal.dto.TaskReviewResponseDTO;
import com.thrikaal.dto.UpdateTaskRequestDTO;
import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.SelfTask;
import com.thrikaal.entity.Task;
import com.thrikaal.entity.TaskAssignment;
import com.thrikaal.entity.TaskReview;
import com.thrikaal.entity.Team;
import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.RatingValue;
import com.thrikaal.enums.TaskStatus;
import com.thrikaal.exception.DepartmentRequiredException;
import com.thrikaal.exception.EmployeeNotFoundException;
import com.thrikaal.exception.InvalidAssignmentException;
import com.thrikaal.exception.TaskNotFoundException;
import com.thrikaal.exception.TeamNotFoundException;
import com.thrikaal.repo.SelfTaskRepository;
import com.thrikaal.repo.TaskAssignmentRepository;
import com.thrikaal.repo.TaskRepository;
import com.thrikaal.repo.TaskReviewRepository;
import com.thrikaal.repo.TeamRepository;
import com.thrikaal.service.TaskService;
import com.thrikaal.securityconfig.CurrentUser;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.thrikaal.dto.AuditRequest;

/**
 * TaskServiceImpl
 *
 * Core Business Service responsible for:
 * -------------------------------------------------- 1. Task creation (Employee
 * / Team / Department based assignment) 2. Task assignment management 3. SLA
 * calculation based on priority 4. Task lifecycle management (Create, Update,
 * Delete, Status updates) 5. Task reviews and rating aggregation 6. Employee
 * performance analytics (KPI, Ratings) 7. Audit logging integration 8.
 * Notification integration
 *
 * Architecture Notes: -------------------------------------------------- - Uses
 * Feign Clients for cross-service communication: - UserServiceClient (Employee
 * validation & data) - NotificationClient (Real-time alerts) - AuditFeignClient
 * (Audit trail logging)
 *
 * - Follows Transactional boundary for data consistency - Uses TaskAssignment
 * entity to support multi-user assignments - Supports hierarchical task state
 * recalculation
 *
 * Design Strategy: -------------------------------------------------- - Single
 * Task entity per request - Separate TaskAssignment entity for each employee -
 * Aggregated status calculation at parent Task level
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

	private final TaskRepository taskRepository;
	private final TeamRepository teamRepository;
	private final TaskReviewRepository taskReviewRepository;
	private final NotificationClient notificationClient;
	private final SelfTaskRepository selfTaskRepository;
	private final AuditFeignClient auditFeignClient;
	private final UserServiceClient userServiceClient;
	private final TaskAssignmentRepository taskAssignmentRepository;

	private String getCurrentEmployeeId() {
		return CurrentUser.getCurrentUser().getEmployeeId();
	}

	private String getCurrentUserRole() {
		return CurrentUser.getCurrentUser().getAuthorities().stream().findFirst().map(a -> a.getAuthority())
				.orElse("UNKNOWN");
	}

	/**
	 * Creates a task and assigns it based on AssigneeType.
	 *
	 * Assignment Types: ------------------- 1. EMPLOYEE → Single employee
	 * assignment 2. TEAM → All members of a team 3. DEPARTMENT → All employees in a
	 * department
	 *
	 * Business Flow: ------------------- 1. Validate assignment rules 2. Calculate
	 * SLA due date based on priority 3. Create single Task entity 4. Create
	 * TaskAssignment entries per employee 5. Send Notification to assigned
	 * employees 6. Log Audit entry
	 *
	 * @param request   Task creation payload
	 * @param createdBy Employee creating the task
	 * @return TaskResponseDTO
	 */
	@Override
	@Transactional
	public TaskResponseDTO createTask(CreateTaskRequestDTO request, String createdBy) {
 
		// SLA Due Date is dynamically calculated based on task priority configuration.
		// Higher priority → shorter SLA window.
		OffsetDateTime now = OffsetDateTime.now();
		OffsetDateTime slaDueAt = now.plus(request.getPriority().getSlaDuration());

		// ================= TEAM ASSIGNMENT STRATEGY =================
		// Creates ONE parent Task
		// Creates multiple TaskAssignment entries (one per team member)
		// Sends notification individually
		// ================= TEAM =================
		if (request.getAssigneeType() == AssigneeType.TEAM) {

			if (request.getTeamId() == null)
				throw new InvalidAssignmentException("TeamId is required for TEAM assignment");

			if (request.getEmployeeId() != null || request.getDepartment() != null)
				throw new InvalidAssignmentException("Do not send employeeId or department for TEAM assignment");

			Team team = teamRepository.findById(request.getTeamId())
					.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + request.getTeamId()));

			if (team.getEmployeeIds() == null || team.getEmployeeIds().isEmpty())
				throw new EmployeeNotFoundException("No employees found in the team");

			// ✅ Create ONE task only
			Task task = Task.builder().title(request.getTitle()).description(request.getDescription())
					.assigneeType(AssigneeType.TEAM).assigneeTeamId(request.getTeamId()).priority(request.getPriority())
					.slaDueAt(slaDueAt).deadlineAt(request.getDeadlineAt()).createdBy(createdBy)
					.status(TaskStatus.ASSIGNED).active(true).build();

			taskRepository.save(task);

			List<TaskAssignment> assignments = new ArrayList<>();
			List<AssignedEmployeeDTO> assignedList = new ArrayList<>();

			for (String employeeId : team.getEmployeeIds()) {

				UserDTO user = userServiceClient.getEmployeeByEmployeeId(employeeId);

				if (user == null)
					throw new EmployeeNotFoundException("Employee not found: " + employeeId);

				TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
						.employeeName(user.getUsername()).employeeEmail(user.getEmail())
						.department(user.getDepartment()).status(TaskStatus.ASSIGNED).assignedAt(OffsetDateTime.now())
						.build();

				assignments.add(assignment);

				assignedList.add(AssignedEmployeeDTO.builder().taskId(task.getTaskId()).employeeId(user.getEmployeeId())
						.employeeName(user.getUsername()).employeeEmail(user.getEmail())
						.department(user.getDepartment()).status(TaskStatus.ASSIGNED).build());

				sendNotification(user.getEmployeeId(), request, createdBy);
			}

			taskAssignmentRepository.saveAll(assignments);

			sendAudit(task);

			return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
					.description(task.getDescription()).assigneeType(AssigneeType.TEAM).teamId(request.getTeamId())
					.priority(task.getPriority()).slaDueAt(task.getSlaDueAt()).deadlineAt(task.getDeadlineAt())
					.status(task.getStatus()).message("Task assigned successfully to team")
					.totalTasksCreated(assignedList.size()).assignedEmployees(assignedList).build();
		}

		// ================= DEPARTMENT ASSIGNMENT STRATEGY =================
		// Creates ONE parent Task
		// Fetches all employees in department via UserService
		// Creates assignment entry per employee
		// ================= DEPARTMENT =================
		if (request.getAssigneeType() == AssigneeType.DEPARTMENT) {

			if (request.getDepartment() == null)
				throw new DepartmentRequiredException("Department is required for DEPARTMENT assignment");

			if (request.getEmployeeId() != null || request.getTeamId() != null)
				throw new InvalidAssignmentException("Do not send employeeId or teamId for DEPARTMENT assignment");

			List<UserDTO> employees = userServiceClient.getEmployeesByDepartment(request.getDepartment());

			if (employees == null || employees.isEmpty())
				throw new EmployeeNotFoundException("No employees found in department: " + request.getDepartment());

			// ✅ Create ONE task only
			Task task = Task.builder().title(request.getTitle()).description(request.getDescription())
					.assigneeType(AssigneeType.DEPARTMENT).department(request.getDepartment())
					.priority(request.getPriority()).slaDueAt(slaDueAt).deadlineAt(request.getDeadlineAt())
					.createdBy(createdBy).status(TaskStatus.ASSIGNED).active(true).build();

			taskRepository.save(task);

			List<TaskAssignment> assignments = new ArrayList<>();
			List<AssignedEmployeeDTO> assignedList = new ArrayList<>();

			for (UserDTO user : employees) {

				TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
						.employeeName(user.getUsername()).employeeEmail(user.getEmail())
						.department(user.getDepartment()).status(TaskStatus.ASSIGNED).assignedAt(OffsetDateTime.now())
						.build();

				assignments.add(assignment);

				assignedList.add(AssignedEmployeeDTO.builder().taskId(task.getTaskId()).employeeId(user.getEmployeeId())
						.employeeName(user.getUsername()).employeeEmail(user.getEmail())
						.department(user.getDepartment()).status(TaskStatus.ASSIGNED).build());

				sendNotification(user.getEmployeeId(), request, createdBy);
			}

			taskAssignmentRepository.saveAll(assignments);

			sendAudit(task);

			return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
					.description(task.getDescription()).assigneeType(AssigneeType.DEPARTMENT)
					.department(request.getDepartment()).priority(task.getPriority()).slaDueAt(task.getSlaDueAt())
					.deadlineAt(task.getDeadlineAt()).status(task.getStatus())
					.message("Task assigned successfully to department").totalTasksCreated(assignedList.size())
					.assignedEmployees(assignedList).build();
		}

		// ================= SINGLE EMPLOYEE ASSIGNMENT =================
		// Direct assignment to one validated employee
		// ================= EMPLOYEE =================
		if (request.getAssigneeType() == AssigneeType.EMPLOYEE) {

			if (request.getEmployeeId() == null)
				throw new InvalidAssignmentException("EmployeeId is required");

			if (request.getTeamId() != null || request.getDepartment() != null)
				throw new InvalidAssignmentException("Do not send teamId or department for EMPLOYEE assignment");

			UserDTO user = userServiceClient.getEmployeeByEmployeeId(request.getEmployeeId());

			if (user == null)
				throw new EmployeeNotFoundException("Employee not found: " + request.getEmployeeId());

			// Step 1: Build & Save Task
			Task task = buildTask(request, createdBy, slaDueAt, user, null, AssigneeType.EMPLOYEE, 1);

			task = taskRepository.save(task);

			// Step 2: Create TaskAssignment
			TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
					.employeeName(user.getUsername()).employeeEmail(user.getEmail()).department(user.getDepartment())
					.status(TaskStatus.ASSIGNED).assignedAt(OffsetDateTime.now()).build();

			taskAssignmentRepository.save(assignment);

			// Step 3: Response DTO
			AssignedEmployeeDTO assigned = AssignedEmployeeDTO.builder().taskId(task.getTaskId())
					.employeeId(user.getEmployeeId()).employeeName(user.getUsername()).employeeEmail(user.getEmail())
					.department(user.getDepartment()).status(TaskStatus.ASSIGNED).build();

			// Step 4: Notification & Audit
			sendNotification(user.getEmployeeId(), request, createdBy);
			sendAudit(task);

			return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
					.description(task.getDescription()).assigneeType(AssigneeType.EMPLOYEE).priority(task.getPriority())
					.slaDueAt(slaDueAt).status(TaskStatus.ASSIGNED).department(task.getDepartment())
					.deadlineAt(task.getDeadlineAt()).message("Task assigned successfully").totalTasksCreated(1)
					.assignedEmployees(List.of(assigned)).build();
		}

		throw new InvalidAssignmentException("Invalid assignee type");
	}

	/**
	 * Utility method to construct Task entity.
	 *
	 * Used for: - Employee assignment scenario - Centralizing Task entity creation
	 * logic
	 */
	private Task buildTask(CreateTaskRequestDTO request, String createdBy, OffsetDateTime slaDueAt, UserDTO user,
			Long teamId, AssigneeType assignType, int count) {

		return Task.builder().title(request.getTitle()).description(request.getDescription()).assigneeType(assignType)
				.assigneeTeamId(teamId).department(user.getDepartment()).priority(request.getPriority())
				.slaDueAt(slaDueAt).deadlineAt(request.getDeadlineAt()).createdBy(createdBy).status(TaskStatus.ASSIGNED)
				.totalTasksCreated(count).active(true).build();
	}

	/**
	 * Sends audit log to Audit Service.
	 *
	 * Failure Safe Design: - Audit failure does NOT break main transaction. -
	 * Wrapped in try-catch to prevent business interruption.
	 */
	private void sendAudit(Task task) {
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("CREATE_TASK").message("Task created successfully")
					.module("TASK").entity("Task").entityId(task.getTaskId().toString()).serviceName("task-service")
					.details("{\"title\":\"" + task.getTitle() + "\"}").build());
		} catch (Exception ex) {
			System.out.println("Audit failed (CREATE_TASK): " + ex.getMessage());
		}
	}

	private void sendNotification(String employeeId, CreateTaskRequestDTO request, String createdBy) {

		String title = "Task Assigned: " + request.getTitle();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeId(employeeId);
		dto.setMessage(request.getDescription());
		dto.setTitle(title);

		notificationClient.createNotificationForServices(dto);
	}

	/**
	 * Creates a personal self-task for the logged-in employee.
	 *
	 * Characteristics: - Not part of TaskAssignment table - Owned solely by the
	 * creator - Sends self-notification - Audit logged
	 */
	@Override
	public TaskResponseDTO selfTask(@Valid SelfTaskDTO request, String employeeId) {

		SelfTask task = SelfTask.builder().title(request.getTitle()).description(request.getDescription()).active(true)
				.build();

		selfTaskRepository.save(task);

		String title = "Self Task Created " + request.getTitle();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(employeeId);
		dto.setEmployeeId(employeeId);
		dto.setMessage(request.getDescription());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("CREATE_SELF_TASK").message("Self task created").module("TASK")
					.entity("Task").entityId(task.getTaskId().toString()).serviceName("task-service")
					.details("{\"title\":\"" + task.getTitle() + "\"}").build());

		} catch (Exception ex) {
			System.out.println("Audit failed (CREATE_SELF_TASK): " + ex.getMessage());
		}

		return mapToSelfResponse(task);
	}

	@Override
	public List<TaskResponseDTO> getAllTasks() {
		return taskRepository.findByActiveTrueOrderByCreatedAtDesc().stream().map(this::mapToResponse).toList();
	}

	@Override
	public List<TaskResponseDTO> getAllSelfTasks() {
		return selfTaskRepository.findByActiveTrueOrderByCreatedAtDesc().stream().map(this::mapToSelfResponse).toList();
	}

	@Override
	public TaskResponseDTO getTaskById(Long taskId) {
		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
		return mapToResponse(task);
	}

	/**
	 * Deletes a task and its assignments.
	 *
	 * Business Flow: 1. Fetch Task 2. Notify all assigned employees 3. Delete
	 * TaskAssignment entries 4. Delete parent Task 5. Log audit entry
	 *
	 * Transactional to ensure atomic deletion.
	 */
	@Override
	@Transactional
	public void deleteTaskById(Long taskId) {

		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));

		// Fetch all assignments
		List<TaskAssignment> assignments = taskAssignmentRepository.findByTask_TaskId(taskId);

		if (assignments == null || assignments.isEmpty()) {
			throw new TaskNotFoundException("No employee assignments found for task id: " + taskId);
		}

		String title = "Task Deleted: " + task.getTitle();

		// ================= SEND NOTIFICATIONS =================
		for (TaskAssignment assignment : assignments) {

			NotificationDto dto = new NotificationDto();
			dto.setCreatedBy(task.getCreatedBy());
			dto.setEmployeeId(assignment.getEmployeeId());
			dto.setTitle(title);
			dto.setMessage("Task '" + task.getTitle() + "' has been deleted.");

			notificationClient.createNotificationForServices(dto);
		}

		// ================= DELETE ASSIGNMENTS =================
		taskAssignmentRepository.deleteAll(assignments);

		// ================= DELETE TASK =================
		taskRepository.delete(task);

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("DELETE_TASK").message("Task deleted successfully")
					.module("TASK").entity("Task").entityId(taskId.toString()).serviceName("task-service")
					.details("{\"title\":\"" + task.getTitle() + "\"}").build());
		} catch (Exception ex) {
			log.warn("Audit failed (DELETE_TASK): {}", ex.getMessage());
		}
	}

	@Override
	public void deleteSelfTaskById(Long taskId) {
		SelfTask task = selfTaskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
		task.setActive(false);
		selfTaskRepository.delete(task);

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("DELETE_TASK").message("Task deleted").module("TASK")
					.entity("Task").entityId(taskId.toString()).serviceName("task-service").details("{}").build());

		} catch (Exception ex) {
			System.out.println("Audit failed (DELETE_TASK): " + ex.getMessage());
		}

		String title = "Task Deleted " + task.getTitle();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(task.getEmployeeId());
		dto.setEmployeeId(task.getEmployeeId());
		dto.setMessage(task.getDescription());
		dto.setTitle(title);

		notificationClient.createNotificationForServices(dto);

	}

	/**
	 * Updates task metadata and optionally reassigns.
	 *
	 * Handles: - Title/Description updates - Deadline updates - Priority change
	 * (Recalculates SLA) - AssigneeType change (Deletes old assignments & recreates
	 * new)
	 *
	 * Sends notifications to all current assigned employees. Logs audit event.
	 */
	@Override
	@Transactional
	public TaskResponseDTO updateTask(Long taskId, UpdateTaskRequestDTO request, String createdBy) {

		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));

		OffsetDateTime slaDueAt = task.getSlaDueAt();

		// ================= BASIC FIELD UPDATE =================
		task.setTitle(request.getTitle());
		task.setDescription(request.getDescription());
		task.setDeadlineAt(request.getDeadlineAt());
		task.setStatus(request.getStatus());

		if (request.getPriority() != null && request.getPriority() != task.getPriority()) {

			task.setPriority(request.getPriority());
			slaDueAt = OffsetDateTime.now().plus(request.getPriority().getSlaDuration());
			task.setSlaDueAt(slaDueAt);
		}

		// ================= CHECK IF ASSIGNEE TYPE CHANGED =================
		boolean assigneeChanged = request.getAssigneeType() != null
				&& request.getAssigneeType() != task.getAssigneeType();

		if (assigneeChanged) {

			// Delete old assignments
			List<TaskAssignment> oldAssignments = taskAssignmentRepository.findByTask_TaskId(taskId);

			taskAssignmentRepository.deleteAll(oldAssignments);

			task.setAssigneeType(request.getAssigneeType());
			task.setAssigneeTeamId(null);
			task.setDepartment(null);

			List<TaskAssignment> newAssignments = new ArrayList<>();

			// ================= EMPLOYEE =================
			if (request.getAssigneeType() == AssigneeType.EMPLOYEE) {

				if (request.getEmployeeId() == null)
					throw new InvalidAssignmentException("EmployeeId required");

				UserDTO user = userServiceClient.getEmployeeByEmployeeId(request.getEmployeeId());

				if (user == null)
					throw new EmployeeNotFoundException("Employee not found: " + request.getEmployeeId());

				TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
						.employeeName(user.getUsername()).employeeEmail(user.getEmail())
						.department(user.getDepartment()).status(TaskStatus.ASSIGNED).assignedAt(OffsetDateTime.now())
						.build();

				newAssignments.add(assignment);

			}

			// ================= TEAM =================
			if (request.getAssigneeType() == AssigneeType.TEAM) {

				if (request.getTeamId() == null)
					throw new InvalidAssignmentException("TeamId required");

				Team team = teamRepository.findById(request.getTeamId())
						.orElseThrow(() -> new TeamNotFoundException("Team not found"));

				task.setAssigneeTeamId(request.getTeamId());

				for (String employeeId : team.getEmployeeIds()) {

					UserDTO user = userServiceClient.getEmployeeByEmployeeId(employeeId);

					TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
							.employeeName(user.getUsername()).employeeEmail(user.getEmail())
							.department(user.getDepartment()).status(TaskStatus.ASSIGNED)
							.assignedAt(OffsetDateTime.now()).build();

					newAssignments.add(assignment);
				}
			}

			// ================= DEPARTMENT =================
			if (request.getAssigneeType() == AssigneeType.DEPARTMENT) {

				if (request.getDepartment() == null)
					throw new DepartmentRequiredException("Department required");

				task.setDepartment(request.getDepartment());

				List<UserDTO> employees = userServiceClient.getEmployeesByDepartment(request.getDepartment());

				for (UserDTO user : employees) {

					TaskAssignment assignment = TaskAssignment.builder().task(task).employeeId(user.getEmployeeId())
							.employeeName(user.getUsername()).employeeEmail(user.getEmail())
							.department(user.getDepartment()).status(TaskStatus.ASSIGNED)
							.assignedAt(OffsetDateTime.now()).build();

					newAssignments.add(assignment);
				}
			}

			taskAssignmentRepository.saveAll(newAssignments);
		}

		taskRepository.save(task);

		// ================= SEND NOTIFICATION TO ALL ASSIGNED =================
		List<TaskAssignment> assignments = taskAssignmentRepository.findByTask_TaskId(taskId);

		for (TaskAssignment assignment : assignments) {

			NotificationDto dto = new NotificationDto();
			dto.setCreatedBy(createdBy);
			dto.setEmployeeId(assignment.getEmployeeId());
			dto.setTitle("Task Updated: " + task.getTitle());
			dto.setMessage(task.getDescription());

			notificationClient.createNotificationForServices(dto);
		}

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("UPDATE_TASK").message("Task updated successfully")
					.module("TASK").entity("Task").entityId(taskId.toString()).serviceName("task-service")
					.details("{\"title\":\"" + task.getTitle() + "\"}").build());
		} catch (Exception ex) {
			log.warn("Audit failed (UPDATE_TASK): {}", ex.getMessage());
		}

		return mapToResponse(task);
	}

	private TaskResponseDTO mapToResponse(Task task) {

		List<TaskAssignment> assignments = taskAssignmentRepository.findByTask_TaskId(task.getTaskId());

		List<AssignedEmployeeDTO> assignedEmployees = assignments.stream()
				.map(a -> AssignedEmployeeDTO.builder().taskId(task.getTaskId()).employeeId(a.getEmployeeId())
						.employeeName(a.getEmployeeName()).employeeEmail(a.getEmployeeEmail())
						.department(a.getDepartment()).status(a.getStatus()).build())
				.toList();

		return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
				.description(task.getDescription()).assigneeType(task.getAssigneeType())
				.teamId(task.getAssigneeTeamId()).department(task.getDepartment()).priority(task.getPriority())
				.slaDueAt(task.getSlaDueAt()).deadlineAt(task.getDeadlineAt()).status(task.getStatus())
				.message("Task fetched successfully").totalTasksCreated(assignedEmployees.size())
				.assignedEmployees(assignedEmployees).build();
	}

	private TaskResponseDTO mapToSelfResponse(SelfTask task) {
		return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
				.description(task.getDescription()).build();
	}

	@Override
	public List<TaskResponseDTO> getAllTasks(String employeeId) {

		List<TaskAssignment> assignments = taskAssignmentRepository.findByEmployeeId(employeeId);

		List<Task> tasks = assignments.stream().map(TaskAssignment::getTask).distinct().toList();

		return tasks.stream().map(this::mapToResponse).toList().reversed();
	}

	/**
	 * Computes employee performance metrics.
	 *
	 * KPI Formula: ---------------- KPI % = (Completed Tasks / Total Assigned
	 * Tasks) * 100
	 *
	 * Average Rating: ---------------- Numeric mapping of RatingValue enum (1–5
	 * scale)
	 *
	 * Aggregates: - Total tasks - Completed tasks - KPI percentage - Average rating
	 */
	@Override
	public List<TaskPerformanceDTO> getPerformance() {

		List<TaskAssignment> assignments = taskAssignmentRepository.findAll();
		List<TaskReview> reviews = taskReviewRepository.findAll();

		Map<String, List<TaskAssignment>> assignmentMap = new HashMap<>();

		// ---- Group assignments by employee ----
		for (TaskAssignment assignment : assignments) {

			String empId = assignment.getEmployeeId();
			if (empId == null)
				continue;

			if (!assignmentMap.containsKey(empId)) {
				assignmentMap.put(empId, new ArrayList<>());
			}

			assignmentMap.get(empId).add(assignment);
		}

		List<TaskPerformanceDTO> result = new ArrayList<>();

		// ---- For each employee ----
		for (String employeeId : assignmentMap.keySet()) {

			List<TaskAssignment> employeeAssignments = assignmentMap.get(employeeId);

			int total = employeeAssignments.size();
			int completed = 0;

			for (TaskAssignment assignment : employeeAssignments) {
				if (assignment.getStatus() == TaskStatus.COMPLETED) {
					completed++;
				}
			}

			double kpi = (total == 0) ? 0 : (completed * 100.0) / total;

			// ⭐ Average Rating Calculation
			int ratingSum = 0;
			int ratingCount = 0;

			for (TaskReview review : reviews) {

				if (review.getEmployeeId() != null && review.getEmployeeId().equals(employeeId)
						&& review.getRating() != null) {

					RatingValue rating = review.getRating();

					int numericValue = 0;

					switch (rating) {
					case ONE:
						numericValue = 1;
						break;
					case TWO:
						numericValue = 2;
						break;
					case THREE:
						numericValue = 3;
						break;
					case FOUR:
						numericValue = 4;
						break;
					case FIVE:
						numericValue = 5;
						break;
					}

					ratingSum += numericValue;
					ratingCount++;
				}
			}

			double avgRating = (ratingCount == 0) ? 0 : (double) ratingSum / ratingCount;

			TaskPerformanceDTO dto = new TaskPerformanceDTO();
			dto.setEmployeeId(employeeId);
			dto.setCompletedTasks(completed);
			dto.setTotalTasks(total);
			dto.setKpiPercentage(kpi);
			dto.setAvgRating(avgRating);

			result.add(dto);
		}

		return result;
	}

	@Override
	public TaskReviewResponseDTO addOrUpdateReview(Long taskId, String reviewerEmployeeId,
			AddTaskReviewRequestDTO request) {

		TaskReview review = taskReviewRepository
				.findByTaskIdAndEmployeeIdAndReviewedBy(taskId, request.getEmployeeId(), reviewerEmployeeId)
				.orElseGet(() -> TaskReview.builder().taskId(taskId).employeeId(request.getEmployeeId())
						.reviewedBy(reviewerEmployeeId).build());

		review.setRating(request.getRating());
		review.setComments(request.getComments());

		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));

		TaskReview saved = taskReviewRepository.save(review);

		String title = "Review From Admin " + task.getTitle();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(reviewerEmployeeId);
		dto.setEmployeeId(request.getEmployeeId());
		dto.setMessage(request.getComments());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);

		return TaskReviewResponseDTO.builder().reviewId(saved.getReviewId()).taskId(saved.getTaskId())
				.employeeId(saved.getEmployeeId()).rating(saved.getRating()).comments(saved.getComments())
				.reviewedBy(saved.getReviewedBy()).createdAt(saved.getCreatedAt()).updatedAt(saved.getUpdatedAt())
				.build();
	}

	/**
	 * Returns Top 5 employees sorted by highest average rating. Manual sorting used
	 * (descending).
	 */
	@Override
	public List<TaskPerformanceDTO> getTop5Employees() {

		List<TaskPerformanceDTO> performanceList = getPerformance();

		// Manual Sorting (Descending by rating)
		for (int i = 0; i < performanceList.size(); i++) {
			for (int j = i + 1; j < performanceList.size(); j++) {

				if (performanceList.get(i).getAvgRating() < performanceList.get(j).getAvgRating()) {

					TaskPerformanceDTO temp = performanceList.get(i);
					performanceList.set(i, performanceList.get(j));
					performanceList.set(j, temp);
				}
			}
		}

		List<TaskPerformanceDTO> top5 = new ArrayList<>();

		int limit = Math.min(5, performanceList.size());

		for (int i = 0; i < limit; i++) {
			top5.add(performanceList.get(i));
		}

		return top5;
	}

	/**
	 * Returns Bottom 5 employees sorted by lowest average rating. Manual sorting
	 * used (ascending).
	 */
	@Override
	public List<TaskPerformanceDTO> getBottom5Employees() {

		List<TaskPerformanceDTO> performanceList = getPerformance();

		// Manual Sorting (Ascending by rating)
		for (int i = 0; i < performanceList.size(); i++) {
			for (int j = i + 1; j < performanceList.size(); j++) {

				if (performanceList.get(i).getAvgRating() > performanceList.get(j).getAvgRating()) {

					TaskPerformanceDTO temp = performanceList.get(i);
					performanceList.set(i, performanceList.get(j));
					performanceList.set(j, temp);
				}
			}
		}

		List<TaskPerformanceDTO> bottom5 = new ArrayList<>();

		int limit = Math.min(5, performanceList.size());

		for (int i = 0; i < limit; i++) {
			bottom5.add(performanceList.get(i));
		}

		return bottom5;
	}

	@Override
	public List<TaskReviewResponseDTO> getReviewsByEmployeeId(String employeeId) {

		List<TaskReview> reviews = taskReviewRepository.findByEmployeeId(employeeId);

		if (reviews.isEmpty()) {
			return List.of();
		}

		return reviews.stream()
	            .map(review -> {

	                Task task = taskRepository.findById(review.getTaskId()).orElse(null);

	                return TaskReviewResponseDTO.builder()
	                        .reviewId(review.getReviewId())
	                        .taskId(review.getTaskId())
	                        .employeeId(review.getEmployeeId())
	                        .rating(review.getRating())
	                        .comments(review.getComments())
	                        .reviewedBy(review.getReviewedBy())
	                        .createdAt(review.getCreatedAt())
	                        .updatedAt(review.getUpdatedAt())
	                        .title(task != null ? task.getTitle() : null)
	                        .description(task != null ? task.getDescription() : null)
	                        .build();
	            })
	            .toList();
	}

	@Override
	public List<TaskReviewResponseDTO> getAllReviews() {

		List<TaskReview> reviews = taskReviewRepository.findAllByOrderByCreatedAtDesc();

		if (reviews.isEmpty()) {
			return List.of();
		}

		return reviews.stream()
	            .map(review -> {

	                Task task = taskRepository.findById(review.getTaskId()).orElse(null);

	                return TaskReviewResponseDTO.builder()
	                        .reviewId(review.getReviewId())
	                        .taskId(review.getTaskId())
	                        .employeeId(review.getEmployeeId())
	                        .rating(review.getRating())
	                        .comments(review.getComments())
	                        .reviewedBy(review.getReviewedBy())
	                        .createdAt(review.getCreatedAt())
	                        .updatedAt(review.getUpdatedAt())
	                        .title(task != null ? task.getTitle() : null)
	                        .description(task != null ? task.getDescription() : null)
	                        .build();
	            })
	            .toList();
	}

	/**
	 * Updates status for a specific employee's task assignment.
	 *
	 * Cascading Status Logic: -------------------------------------------------- -
	 * If ALL assignments COMPLETED → Task = COMPLETED - If ANY INPROGRESS → Task =
	 * INPROGRESS - Else → Task = PENDING
	 *
	 * Also notifies Task creator about status change.
	 */
	@Override
	@Transactional
	public void updateTaskStatus(Long taskId, String employeeId, TaskStatus newStatus) {

		// 1️⃣ Fetch the assignment for the employee
		TaskAssignment assignment = taskAssignmentRepository.findByTask_TaskIdAndEmployeeId(taskId, employeeId)
				.orElseThrow(() -> new RuntimeException("Task assignment not found"));

		// 2️⃣ Update Employee's Assignment Status
		assignment.setStatus(newStatus);
		taskAssignmentRepository.save(assignment);

		// 3️⃣ Recalculate Parent Task Status based on all assignments
		Task task = assignment.getTask();

		List<TaskAssignment> allAssignments = taskAssignmentRepository.findByTask_TaskId(taskId);

		boolean allCompleted = allAssignments.stream().allMatch(a -> a.getStatus() == TaskStatus.COMPLETED);

		boolean anyInProgress = allAssignments.stream().anyMatch(a -> a.getStatus() == TaskStatus.INPROGRESS);

		

		// ---- Update Task Status ----
		if (allCompleted) {
			task.setStatus(TaskStatus.COMPLETED);
		} else if (anyInProgress) {
			task.setStatus(TaskStatus.INPROGRESS);
		} 

		taskRepository.save(task);

		// 4️⃣ Send Notification to Admin
		sendStatusUpdateNotification(task, employeeId, newStatus);
	}

	private void sendStatusUpdateNotification(Task task, String employeeId, TaskStatus status) {

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(employeeId);
		dto.setEmployeeId(task.getCreatedBy());
		dto.setMessage("Task status updated to " + status);
		dto.setTitle(status.toString());
		notificationClient.createNotificationForServices(dto);
	}

	private TaskReviewResponseDTO mapToResponseDTO(TaskReview taskReview) {
		return TaskReviewResponseDTO.builder().comments(taskReview.getComments()).createdAt(taskReview.getCreatedAt())
				.employeeId(taskReview.getEmployeeId()).taskId(taskReview.getTaskId()).rating(taskReview.getRating())
				.reviewedBy(taskReview.getReviewedBy()).reviewId(taskReview.getReviewId())
				.updatedAt(taskReview.getUpdatedAt()).build();
	}
	
	
	@Scheduled(fixedRate = 60000)
	@Transactional
	public void checkAndMarkBreachedTasks() {

	    OffsetDateTime now = OffsetDateTime.parse("2026-03-12T15:20:00+05:30");

	    log.info("Scheduler running at {}", now);

	    List<Task> breachedTasks =
	            taskRepository.findByActiveTrueAndSlaDueAtLessThanEqualAndStatusNot(
	                    now, TaskStatus.COMPLETED);

	    log.info("Breached tasks found {}", breachedTasks.size());

	    for (Task task : breachedTasks) {

	        if (task.getStatus() != TaskStatus.BREACHED) {

	            // Update task status
	            task.setStatus(TaskStatus.BREACHED);
	            taskRepository.save(task);

	            // Fetch assignments of this task
	            List<TaskAssignment> assignments =
	                    taskAssignmentRepository.findByTask_TaskId(task.getTaskId());
	            
	         
	            
	            log.info("Assignments found for task {} : {}", task.getTaskId(), assignments.size());
	            
	            for (TaskAssignment assignment : assignments) {

	                // Skip completed assignments
	                if (assignment.getStatus() == TaskStatus.COMPLETED) {
	                    continue;
	                }

	                // Update only non-completed assignments
	                if (assignment.getStatus() != TaskStatus.BREACHED) {

	                    assignment.setStatus(TaskStatus.BREACHED);
	                    taskAssignmentRepository.save(assignment);
	                }
	            }
	            log.warn("Task {} marked as BREACHED and assignments updated",
	                    task.getTaskId());
	        }
	    }
	}

}
