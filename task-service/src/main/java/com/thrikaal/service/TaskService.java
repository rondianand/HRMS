package com.thrikaal.service;

import com.thrikaal.dto.AddTaskReviewRequestDTO;
import com.thrikaal.dto.CreateTaskRequestDTO;
import com.thrikaal.dto.SelfTaskDTO;
import com.thrikaal.dto.TaskPerformanceDTO;
import com.thrikaal.dto.TaskResponseDTO;
import com.thrikaal.dto.TaskReviewResponseDTO;
import com.thrikaal.dto.UpdateTaskRequestDTO;

import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

public interface TaskService {

    TaskResponseDTO createTask(CreateTaskRequestDTO request, String string);
    List<TaskResponseDTO> getAllTasks();
    TaskResponseDTO getTaskById(UUID taskId);
    void deleteTaskById(UUID taskId);
	TaskResponseDTO updateTask(UUID taskId, @Valid UpdateTaskRequestDTO request, String string);
	TaskResponseDTO selfTask(@Valid SelfTaskDTO request, String employeeId);
	List<TaskResponseDTO> getAllTasks(String employeeId);
	TaskReviewResponseDTO addOrUpdateReview(UUID taskId, String reviewerEmployeeId, AddTaskReviewRequestDTO request);
	List<TaskPerformanceDTO> getPerformance();
	
	List<TaskPerformanceDTO> getTop5Employees();

	List<TaskPerformanceDTO> getBottom5Employees();
	List<TaskReviewResponseDTO> getReviewsByEmployeeId(String employeeId);
	List<TaskReviewResponseDTO> getAllReviews();
	List<TaskResponseDTO> getAllSelfTasks();
	void deleteSelfTaskById(UUID taskId);

}
