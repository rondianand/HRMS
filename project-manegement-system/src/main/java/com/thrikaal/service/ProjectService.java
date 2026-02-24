package com.thrikaal.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.thrikaal.client.UserFeignClient;
import com.thrikaal.dto.ProjectManagerResponseDTO;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectService {

	private final UserFeignClient userFeignClient;

	public List<ProjectManagerResponseDTO> fetchProjectManagers() {

		return userFeignClient.getAllProjectManagers();
	}
}