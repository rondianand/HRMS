package com.thrikaal.service;

import com.thrikaal.dto.*;
import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;

import jakarta.validation.Valid;

import java.util.*;

public interface TaskService {
	TaskResponseDTO createTask(CreateTaskRequestDTO request, String string);

	List<TaskResponseDTO> getAllTasks();

	TaskResponseDTO getTaskById(Long taskId);

	void deleteTaskById(Long taskId);

	TaskResponseDTO updateTask(Long taskId, @Valid UpdateTaskRequestDTO request, String string);

	TaskResponseDTO selfTask(@Valid SelfTaskDTO request, String employeeId);

	List<TaskResponseDTO> getAllTasks(String employeeId);

	TaskReviewResponseDTO addOrUpdateReview(Long taskId, String reviewerEmployeeId, AddTaskReviewRequestDTO request);

	List<TaskPerformanceDTO> getPerformance();

	List<TaskPerformanceDTO> getTop5Employees();

	List<TaskPerformanceDTO> getBottom5Employees();

	List<TaskReviewResponseDTO> getReviewsByEmployeeId(String employeeId);

	List<TaskReviewResponseDTO> getAllReviews();

	List<TaskResponseDTO> getAllSelfTasks();
	
	void deleteSelfTaskById(Long taskId);

	void updateTaskStatus(Long taskId, String employeeId, TaskStatus status, TaskPriority taskPriority, AssigneeType assigneeType);
}