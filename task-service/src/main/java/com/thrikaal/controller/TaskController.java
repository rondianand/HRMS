package com.thrikaal.controller;


import com.thrikaal.dto.AddTaskReviewRequestDTO;
import com.thrikaal.dto.CreateTaskRequestDTO;
import com.thrikaal.dto.SelfTaskDTO;
import com.thrikaal.dto.TaskPerformanceDTO;
import com.thrikaal.dto.TaskResponseDTO;
import com.thrikaal.dto.TaskReviewResponseDTO;
import com.thrikaal.dto.UpdateTaskRequestDTO;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Slf4j
public class TaskController {

    private final TaskService taskService;

    @PreAuthorize("hasAnyRole('ADMIN')")
    @PostMapping
    public TaskResponseDTO createTask(@Valid @RequestBody CreateTaskRequestDTO request,
    		@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return taskService.createTask(request);
    }
    
    
   
    @PostMapping("/self")
    public TaskResponseDTO selfTask(@Valid @RequestBody SelfTaskDTO request,
    		@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return taskService.selfTask(request,user.getEmployeeId());
    }
    
    
    @PreAuthorize("hasAnyRole('ADMIN')")
    @PutMapping("/{taskId}")
    public TaskResponseDTO updateTask(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequestDTO request,
            @AuthenticationPrincipal CurrentUser user) {

        validateAuth(user);
        return taskService.updateTask(taskId, request);
    }


    @GetMapping
    public List<TaskResponseDTO> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/{taskId}")
    public TaskResponseDTO getTaskById(@PathVariable UUID taskId) {
        return taskService.getTaskById(taskId);
    }
    
    @GetMapping("/task/{employeeId}")
    public List<TaskResponseDTO> getTaskByEmployeeId(@PathVariable String employeeId) {
        return taskService.getAllTasks(employeeId);
    }

    @DeleteMapping("/{taskId}")
    public void deleteTask(@PathVariable UUID taskId) {
        taskService.deleteTaskById(taskId);
    }
    
    
    private void validateAuth(CurrentUser user) {
        if (user == null || user.getEmployeeId() == null) {
            log.error("Unauthorized access attempt");
            throw new UnauthorizedException("Authentication required");
        }
    }
    
  
    @GetMapping("/top-performers")
    public List<TaskPerformanceDTO> getTopPerformers() {
        return taskService.getTop5Employees();
    }

    @GetMapping("/low-performers")
    public List<TaskPerformanceDTO> getLowPerformers() {
        return taskService.getBottom5Employees();
    }

    
    @GetMapping("/summary")
    public List<TaskPerformanceDTO> getTaskPerformance() {
        return taskService.getPerformance();
    }
    
    
    // ✅ Add / Update review for a specific task (authenticated reviewer via gateway header)
    @PostMapping("/tasks/{taskId}")
    public TaskReviewResponseDTO addReviewForTask(
            @PathVariable UUID taskId,
            @AuthenticationPrincipal CurrentUser user,
            @Valid @RequestBody AddTaskReviewRequestDTO request
    ) {
        return taskService.addOrUpdateReview(taskId, user.getEmployeeId(), request);
    }
}
