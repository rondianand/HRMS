package com.thrikaal.controller;

import com.thrikaal.dto.*;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller responsible for managing task operations.
 *
 * This controller handles: - Task creation (assigned and self) - Task updates
 * and status changes - Task retrieval (individual and bulk) - Task deletion -
 * Performance analytics - Task reviews
 *
 * All authenticated endpoints require a valid {@link CurrentUser}.
 *
 * Base URL: /api/tasks
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

	private final TaskService taskService;

	/**
	 * Creates a task assigned to an employee, team, or department.
	 *
	 * Business Flow: - Validates request payload - Verifies authenticated user -
	 * Delegates task creation to service layer
	 *
	 * @param request Task creation payload
	 * @param user    Authenticated user
	 * @return Created TaskResponseDTO
	 */
	@PostMapping("/create")
	public TaskResponseDTO createTask(@Valid @RequestBody CreateTaskRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);
		return taskService.createTask(request, user.getEmployeeId());
	}

	/**
	 * Creates a self-assigned task for the authenticated employee.
	 *
	 * @param request Self task payload
	 * @param user    Authenticated user
	 * @return Created TaskResponseDTO
	 */
	@PostMapping("/self")
	public TaskResponseDTO selfTask(@Valid @RequestBody SelfTaskDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);
		return taskService.selfTask(request, user.getEmployeeId());
	}

	/**
	 * Updates an existing task.
	 *
	 * @param taskId  Task identifier
	 * @param request Updated task details
	 * @param user    Authenticated user
	 * @return Updated TaskResponseDTO
	 */
	@PutMapping("/update/{taskId}")
	public TaskResponseDTO updateTask(@PathVariable Long taskId, @Valid @RequestBody UpdateTaskRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);
		return taskService.updateTask(taskId, request, user.getEmployeeId());
	}

	/**
	 * Retrieves all tasks in the system.
	 *
	 * @return List of all tasks
	 */
	@GetMapping("/getAll")
	public List<TaskResponseDTO> getAllTasks() {
		return taskService.getAllTasks();
	}

	/**
	 * Deletes a task by its ID.
	 *
	 * @param taskId Task identifier
	 */
	@DeleteMapping("/delete/{taskId}")
	public void deleteTask(@PathVariable Long taskId) {
		taskService.deleteTaskById(taskId);
	}

	/**
	 * Deletes a self-assigned task by ID.
	 *
	 * @param taskId Task identifier
	 */
	@DeleteMapping("/self/delete/{taskId}")
	public void deleteSelfTask(@PathVariable Long taskId) {
		taskService.deleteSelfTaskById(taskId);
	}

	/**
	 * Validates that the current user is authenticated.
	 *
	 * @param user Current authenticated user
	 * @throws UnauthorizedException if authentication is missing
	 */
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedException("Authentication required");
		}
	}

	/**
	 * Retrieves top 5 performing employees based on completed tasks.
	 *
	 * @return List of top performers
	 */
	@GetMapping("/top-performers")
	public List<TaskPerformanceDTO> getTopPerformers() {
		return taskService.getTop5Employees();
	}

	/**
	 * Retrieves task details by ID.
	 *
	 * @param taskId Task identifier
	 * @return TaskResponseDTO
	 */
	@GetMapping("/get/{taskId}")
	public TaskResponseDTO getTaskById(@PathVariable Long taskId) {
		return taskService.getTaskById(taskId);
	}

	/**
	 * Retrieves all tasks assigned to a specific employee.
	 *
	 * @param employeeId Employee identifier
	 * @return List of tasks
	 */
	@GetMapping("/task/{employeeId}")
	public List<TaskResponseDTO> getTaskByEmployeeId(@PathVariable String employeeId) {
		return taskService.getAllTasks(employeeId);
	}

	/**
	 * Retrieves tasks assigned to the currently authenticated employee.
	 *
	 * @param user Authenticated user
	 * @return List of tasks
	 */
	@GetMapping("/mytasks")
	public List<TaskResponseDTO> getMyTasks(@AuthenticationPrincipal CurrentUser user) {
		return taskService.getAllTasks(user.getEmployeeId());
	}

	/**
	 * Retrieves all self-created tasks.
	 *
	 * @return List of self tasks
	 */
	@GetMapping("/selftasks")
	public List<TaskResponseDTO> getAllSelfTasks() {
		return taskService.getAllSelfTasks();
	}

	/**
	 * Updates the status of a task.
	 *
	 * @param taskId  Task identifier
	 * @param request Status update payload
	 * @param user    Authenticated user
	 * @return Success message
	 */
	@PutMapping("/status/{taskId}")
	public ResponseEntity<String> updateStatus(@PathVariable Long taskId, @RequestBody UpdateStatusRequest request,
			@AuthenticationPrincipal CurrentUser user) {

		taskService.updateTaskStatus(taskId, user.getEmployeeId(), request.getStatus(),request.getPriority(),request.getAssigneeType());

		return ResponseEntity.ok("Status updated successfully");
	}

	/**
	 * Retrieves bottom 5 performing employees.
	 *
	 * @return List of low performers
	 */
	@GetMapping("/low-performers")
	public List<TaskPerformanceDTO> getLowPerformers() {
		return taskService.getBottom5Employees();
	}

	/**
	 * Retrieves overall task performance summary.
	 *
	 * @return Performance metrics
	 */
	@GetMapping("/summary")
	public List<TaskPerformanceDTO> getTaskPerformance() {
		return taskService.getPerformance();
	}

	/**
	 * Adds or updates a review for a specific task.
	 *
	 * @param taskId  Task identifier
	 * @param user    Authenticated user
	 * @param request Review payload
	 * @return TaskReviewResponseDTO
	 */
	@PostMapping("/review/{taskId}")
	public TaskReviewResponseDTO addReviewForTask(@PathVariable Long taskId, @AuthenticationPrincipal CurrentUser user,
			@Valid @RequestBody AddTaskReviewRequestDTO request) {
		return taskService.addOrUpdateReview(taskId, user.getEmployeeId(), request);
	}

	/**
	 * Retrieves reviews for the currently authenticated employee.
	 *
	 * @param user Authenticated user
	 * @return List of reviews
	 */
	@GetMapping("/reviews")
	public List<TaskReviewResponseDTO> getReviewsByEmployeeId(@AuthenticationPrincipal CurrentUser user) {
		return taskService.getReviewsByEmployeeId(user.getEmployeeId());
	}

	/**
	 * Retrieves all task reviews in the system.
	 *
	 * @return List of all reviews
	 */
	@GetMapping("/allReviews")
	public List<TaskReviewResponseDTO> getAllReviews() {
		return taskService.getAllReviews();
	}
}