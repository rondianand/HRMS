package com.thrikaal.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import com.thrikaal.dto.ProjectManagerResponseDTO;

@FeignClient(name = "user-service")
public interface UserFeignClient {

	@GetMapping("/api/users/project-managers")
	List<ProjectManagerResponseDTO> getAllProjectManagers();
}