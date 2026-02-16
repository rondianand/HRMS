package com.thrikaal.feign;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.dto.TaskPerformanceDTO;

@FeignClient(name = "task-service")
public interface TaskClient {

	@GetMapping("/api/tasks/summary")
	List<TaskPerformanceDTO> getTaskPerformance();

	@GetMapping("/api/tasks/top-performers")
	List<TaskPerformanceDTO> getTopPerformers();

	@GetMapping("/api/tasks/low-performers")
	List<TaskPerformanceDTO> getLowPerformers();
}

