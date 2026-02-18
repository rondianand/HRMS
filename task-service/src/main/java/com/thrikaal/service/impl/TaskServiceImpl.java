package com.thrikaal.service.impl;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.client.UserServiceClient;
import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.dto.AddTaskReviewRequestDTO;
import com.thrikaal.dto.CreateTaskRequestDTO;
import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.SelfTaskDTO;
import com.thrikaal.dto.TaskPerformanceDTO;
import com.thrikaal.dto.TaskResponseDTO;
import com.thrikaal.dto.TaskReviewResponseDTO;
import com.thrikaal.dto.UpdateTaskRequestDTO;
import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.SelfTask;
import com.thrikaal.entity.Task;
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
import com.thrikaal.repo.TaskRepository;
import com.thrikaal.repo.TaskReviewRepository;
import com.thrikaal.repo.TeamRepository;
import com.thrikaal.service.TaskService;
import com.thrikaal.securityconfig.CurrentUser;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.thrikaal.dto.AuditRequest;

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

	private String getCurrentEmployeeId() {
		return CurrentUser.getCurrentUser().getEmployeeId();
	}

	private String getCurrentUserRole() {
		return CurrentUser.getCurrentUser().getAuthorities().stream().findFirst().map(a -> a.getAuthority())
				.orElse("UNKNOWN");
	}

//
//    @Override
//    public TaskResponseDTO createTask(CreateTaskRequestDTO request,String createdBy) {
//
//        // ---- Assignment validation ----
//     
//        if (request.getAssigneeType() == AssigneeType.TEAM) {
//            if (request.getTeamId() == null)
//                throw new InvalidAssignmentException("TeamId is required for TEAM assignment");
//
//           Team team= teamRepository.findById(request.getTeamId())
//                    .orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + request.getTeamId()));
//           
//        }
//
//        if (request.getAssigneeType() == AssigneeType.DEPARTMENT) {
//            if (request.getDepartment() == null)
//                throw new DepartmentRequiredException("DepartmentId is required for DEPARTMENT assignment");
//        }
//
//        OffsetDateTime now = OffsetDateTime.now();
//        OffsetDateTime slaDueAt = now.plus(request.getPriority().getSlaDuration());
//
//        Task task = Task.builder()
//                .title(request.getTitle())
//                .description(request.getDescription())
//                .assigneeType(request.getAssigneeType())
//                .assigneeEmployeeId(request.getEmployeeId())
//                .assigneeTeamId(request.getTeamId())
//                .assigneeDepartment(request.getDepartment())
//                .priority(request.getPriority())
//                .slaDueAt(slaDueAt)
//                .createdBy(createdBy)
//                .deadlineAt(request.getDeadlineAt())
//                .status(TaskStatus.PENDING)
//                .active(true)
//                .build();
//
//        taskRepository.save(task);
//        
//        String title="Task Assigned "+request.getTitle();
//		
//		
//		NotificationDto dto=new NotificationDto();
//		dto.setCreatedBy(createdBy);
//		dto.setEmployeeId(request.getEmployeeId());
//		dto.setMessage(request.getDescription());
//		dto.setTitle(title);
//		notificationClient.createNotificationForServices(dto);
//
//		  // ================= AUDIT =================
//    try
//    {
//
//            auditFeignClient.logAudit(
//                    AuditRequest.builder()
//                            .level("CREATE")
//                            .user(getCurrentEmployeeId())
//                            .role(getCurrentUserRole())
//                            .action("CREATE_TASK")
//                            .message("Task created successfully")
//                            .module("TASK")
//                            .entity("Task")
//                            .entityId(task.getTaskId().toString())
//                            .serviceName("task-service")
//                            .details("{\"title\":\"" + task.getTitle() + "\"}")
//                            .build()
//            );
//
//        } catch (Exception ex) {
//            System.out.println("Audit failed (CREATE_TASK): " + ex.getMessage());
//        }
//
//        
//        return mapToResponse(task);
//    }
//	

	@Override
	@Transactional
	public TaskResponseDTO createTask(CreateTaskRequestDTO request, String createdBy) {

		OffsetDateTime now = OffsetDateTime.now();
		OffsetDateTime slaDueAt = now.plus(request.getPriority().getSlaDuration());

		// ================= TEAM =================
		if (request.getAssigneeType() == AssigneeType.TEAM) {

			if (request.getTeamId() == null)
				throw new InvalidAssignmentException("TeamId is required for TEAM assignment");

			Team team = teamRepository.findById(request.getTeamId())
					.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + request.getTeamId()));

			if (team.getEmployeeIds() == null || team.getEmployeeIds().isEmpty())
				throw new EmployeeNotFoundException("No employees found in the team");

			int totalTasks = team.getEmployeeIds().size();

			team.getEmployeeIds().forEach(employeeId -> {

			    Task task = buildTask(request, createdBy, slaDueAt,
			            employeeId,
			            team.getTeamId(),
			            request.getDepartment(),request.getAssigneeType(),totalTasks);
			    		
			    taskRepository.save(task);

			    sendNotification(employeeId, request, createdBy);
			    sendAudit(task);
			});

			return TaskResponseDTO.builder()
			        .message("Task assigned successfully to team")
			        .totalTasksCreated(totalTasks)
			        .build();

		}

		// ================= DEPARTMENT =================
		if (request.getAssigneeType() == AssigneeType.DEPARTMENT) {

			if (request.getDepartment() == null)
				throw new DepartmentRequiredException("Department is required for DEPARTMENT assignment");

			List<UserDTO> employees = userServiceClient.getEmployeesByDepartment(request.getDepartment());

			if (employees == null || employees.isEmpty())
				throw new EmployeeNotFoundException("No employees found in department: " + request.getDepartment());

			int totalTasks = employees.size();
			
			
			employees.forEach(employee -> {

				Task task = buildTask(request, createdBy, slaDueAt, employee.getEmployeeId(), null,
						request.getDepartment(),request.getAssigneeType(),totalTasks);

				taskRepository.save(task);

				sendNotification(employee.getEmployeeId(), request, createdBy);
				sendAudit(task);
			});

			return TaskResponseDTO.builder()
			        .message("Task assigned successfully to department")
			        .totalTasksCreated(totalTasks)
			        .build();
		}

		// ================= EMPLOYEE =================
		if (request.getAssigneeType() == AssigneeType.EMPLOYEE) {

			if (request.getEmployeeId() == null)
				throw new InvalidAssignmentException("EmployeeId is required");

			Task task = buildTask(request, createdBy, slaDueAt, request.getEmployeeId(), null, request.getDepartment(),request.getAssigneeType(),1);

			taskRepository.save(task);

			sendNotification(request.getEmployeeId(), request, createdBy);
			sendAudit(task);

			return mapToResponse(task);
		}

		throw new InvalidAssignmentException("Invalid assignee type");
	}

	private Task buildTask(CreateTaskRequestDTO request, String createdBy, OffsetDateTime slaDueAt, String employeeId,
			UUID teamId, String department,AssigneeType assignType,int count) {

		return Task.builder().title(request.getTitle()).description(request.getDescription())
				.assigneeType(assignType).assigneeEmployeeId(employeeId) // String now
				.assigneeTeamId(teamId).assigneeDepartment(department).priority(request.getPriority())
				.slaDueAt(slaDueAt).createdBy(createdBy).deadlineAt(request.getDeadlineAt()).status(TaskStatus.PENDING)
				.totalTasksCreated(count)
				.active(true).build();
	}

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
	public TaskResponseDTO getTaskById(UUID taskId) {
		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
		return mapToResponse(task);
	}

	@Override
	public void deleteTaskById(UUID taskId) {
		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
		task.setActive(false);
		taskRepository.delete(task);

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
		dto.setCreatedBy(task.getCreatedBy());
		dto.setEmployeeId(task.getAssigneeEmployeeId());
		dto.setMessage(task.getDescription());
		dto.setTitle(title);

		notificationClient.createNotificationForServices(dto);
	}

	@Override
	public void deleteSelfTaskById(UUID taskId) {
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

	@Override
	public TaskResponseDTO updateTask(UUID taskId, UpdateTaskRequestDTO request, String createdBy) {

		Task task = taskRepository.findById(taskId)
				.orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));

		if (request.getAssigneeType() == AssigneeType.TEAM) {
			if (request.getTeamId() == null)
				throw new InvalidAssignmentException("TeamId is required for TEAM assignment");

			teamRepository.findById(request.getTeamId())
					.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + request.getTeamId()));

			task.setAssigneeTeamId(request.getTeamId());
			task.setAssigneeEmployeeId(null);
			task.setAssigneeDepartment(null);
		}

		if (request.getAssigneeType() == AssigneeType.DEPARTMENT) {
			if (request.getDepartment() == null)
				throw new DepartmentRequiredException("DepartmentId is required for DEPARTMENT assignment");

			task.setAssigneeDepartment(request.getDepartment());
			task.setAssigneeEmployeeId(null);
			task.setAssigneeTeamId(null);
		}

		// ---- Update basic fields ----
		task.setTitle(request.getTitle());
		task.setDescription(request.getDescription());
		task.setAssigneeType(request.getAssigneeType());
		task.setDeadlineAt(request.getDeadlineAt());
		task.setStatus(request.getStatus());

		// ---- Priority & SLA recalculation ----
		if (request.getPriority() != null && request.getPriority() != task.getPriority()) {

			task.setPriority(request.getPriority());
			task.setSlaDueAt(OffsetDateTime.now().plus(request.getPriority().getSlaDuration()));
		}

		taskRepository.save(task);

		String title = "Task Updated " + request.getTitle();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeId(request.getEmployeeId());
		dto.setMessage(request.getDescription());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("UPDATE_TASK").message("Task updated").module("TASK")
					.entity("Task").entityId(taskId.toString()).serviceName("task-service")
					.details("{\"title\":\"" + task.getTitle() + "\"}").build());

		} catch (Exception ex) {
			System.out.println("Audit failed (UPDATE_TASK): " + ex.getMessage());
		}

		return mapToResponse(task);
	}

	private TaskResponseDTO mapToResponse(Task task) {
		return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
				.description(task.getDescription()).assigneeType(task.getAssigneeType())
				.employeeId(task.getAssigneeEmployeeId()).teamId(task.getAssigneeTeamId())
				.department(task.getAssigneeDepartment()).priority(task.getPriority()).slaDueAt(task.getSlaDueAt())
				.deadlineAt(task.getDeadlineAt()).status(task.getStatus()).totalTasksCreated(task.getTotalTasksCreated())
				.build();
	}

	private TaskResponseDTO mapToSelfResponse(SelfTask task) {
		return TaskResponseDTO.builder().taskId(task.getTaskId()).title(task.getTitle())
				.description(task.getDescription()).build();
	}

	@Override
	public List<TaskResponseDTO> getAllTasks(String employeeId) {
		List<Task> tasks = taskRepository.findByAssigneeEmployeeId(employeeId);

		System.out.println("Tasks found: " + tasks.size());

		return tasks.stream().map(this::mapToResponse).toList().reversed();
	}

	@Override
	public List<TaskPerformanceDTO> getPerformance() {

		List<Task> tasks = taskRepository.findAll();
		List<TaskReview> reviews = taskReviewRepository.findAll();

		Map<String, List<Task>> taskMap = new HashMap<>();

		// ---- Group tasks by employee manually ----
		for (Task task : tasks) {

			String empId = task.getAssigneeEmployeeId();
			if (empId == null)
				continue;

			if (!taskMap.containsKey(empId)) {
				taskMap.put(empId, new ArrayList<>());
			}

			taskMap.get(empId).add(task);
		}

		List<TaskPerformanceDTO> result = new ArrayList<>();

		// ---- For each employee ----
		for (String employeeId : taskMap.keySet()) {

			List<Task> employeeTasks = taskMap.get(employeeId);

			int total = employeeTasks.size();
			int completed = 0;

			for (Task task : employeeTasks) {
				if (task.getStatus() == TaskStatus.COMPLETED) {
					completed++;
				}
			}

			double kpi = (total == 0) ? 0 : (completed * 100.0) / total;

			// ⭐ Average Rating Calculation (Manual)
			int ratingSum = 0;
			int ratingCount = 0;

			for (TaskReview review : reviews) {

				if (review.getEmployeeId() != null && review.getEmployeeId().equals(employeeId)
						&& review.getRating() != null) {

					RatingValue rating = review.getRating();

					int numericValue = 0;

					// Convert ENUM to number manually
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
	public TaskReviewResponseDTO addOrUpdateReview(UUID taskId, String reviewerEmployeeId,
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
				.map(review -> TaskReviewResponseDTO.builder().reviewId(review.getReviewId()).taskId(review.getTaskId())
						.employeeId(review.getEmployeeId()).rating(review.getRating()).comments(review.getComments())
						.reviewedBy(review.getReviewedBy()).createdAt(review.getCreatedAt())
						.updatedAt(review.getUpdatedAt()).build())
				.toList();
	}

	@Override
	public List<TaskReviewResponseDTO> getAllReviews() {

		List<TaskReview> reviews = taskReviewRepository.findAllByOrderByCreatedAtDesc();

		if (reviews.isEmpty()) {
			return List.of();
		}

		return reviews.stream().map(this::mapToResponseDTO).toList();
	}

	private TaskReviewResponseDTO mapToResponseDTO(TaskReview taskReview) {
		return TaskReviewResponseDTO.builder().comments(taskReview.getComments()).createdAt(taskReview.getCreatedAt())
				.employeeId(taskReview.getEmployeeId()).taskId(taskReview.getTaskId()).rating(taskReview.getRating())
				.reviewedBy(taskReview.getReviewedBy()).reviewId(taskReview.getReviewId())
				.updatedAt(taskReview.getUpdatedAt()).build();
	}

}
