package com.thrikaal.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.ProjectManagerResponseDTO;
import com.thrikaal.service.ProjectService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

	private final ProjectService projectService;

	@GetMapping("/project-managers")
	public ResponseEntity<List<ProjectManagerResponseDTO>> getPMs() {

		return ResponseEntity.ok(projectService.fetchProjectManagers());
	}
}