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

   
    @PostMapping("/create")
    public TaskResponseDTO createTask(@Valid @RequestBody CreateTaskRequestDTO request,
    		@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return taskService.createTask(request,user.getEmployeeId());
    }
    
    
    @PostMapping("/self")
    public TaskResponseDTO selfTask(@Valid @RequestBody SelfTaskDTO request,
    		@AuthenticationPrincipal CurrentUser user) {
    	validateAuth(user);
        return taskService.selfTask(request,user.getEmployeeId());
    }
    
    
   
    @PutMapping("/update/{taskId}")
    public TaskResponseDTO updateTask(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequestDTO request,
            @AuthenticationPrincipal CurrentUser user) {

        validateAuth(user);
        return taskService.updateTask(taskId, request,user.getEmployeeId());
    }


    @GetMapping("/getAll")
    public List<TaskResponseDTO> getAllTasks() {
        return taskService.getAllTasks();
    }

    @GetMapping("/get/{taskId}")
    public TaskResponseDTO getTaskById(@PathVariable UUID taskId) {
        return taskService.getTaskById(taskId);
    }
    
    @GetMapping("/task/{employeeId}")
    public List<TaskResponseDTO> getTaskByEmployeeId(@PathVariable String employeeId) {
        return taskService.getAllTasks(employeeId);
    }
    
    
    @GetMapping("/mytasks")
    public List<TaskResponseDTO> getMyTasks(@AuthenticationPrincipal CurrentUser user) {
        return taskService.getAllTasks(user.getEmployeeId());
    }
    
    @GetMapping("/selftasks")
    public List<TaskResponseDTO> getAllSelfTasks() {
        return taskService.getAllSelfTasks();
    }

    @DeleteMapping("/delete/{taskId}")
    public void deleteTask(@PathVariable UUID taskId) {
        taskService.deleteTaskById(taskId);
    }
    
    @DeleteMapping("/self/delete/{taskId}")
    public void deleteSelfTask(@PathVariable UUID taskId) {
        taskService.deleteSelfTaskById(taskId);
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
    
    
   
    @PostMapping("/review/{taskId}")
    public TaskReviewResponseDTO addReviewForTask(
            @PathVariable UUID taskId,
            @AuthenticationPrincipal CurrentUser user,
            @Valid @RequestBody AddTaskReviewRequestDTO request
    ) {
        return taskService.addOrUpdateReview(taskId, user.getEmployeeId(), request);
    }
    
    
    @GetMapping("/reviews")
    public List<TaskReviewResponseDTO> getReviewsByEmployeeId(
    		@AuthenticationPrincipal CurrentUser user
    ) {
        return taskService.getReviewsByEmployeeId(user.getEmployeeId());
    }
    
    @GetMapping("/allReviews")
    public List<TaskReviewResponseDTO> getAllReviews() {
        return taskService.getAllReviews();
    }
    
}
