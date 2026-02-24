package com.thrikaal.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.dto.ProjectManagerResponseDTO;
import com.thrikaal.dto.ProjectRequestDTO;
import com.thrikaal.dto.ProjectResponseDTO;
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

	/**
	 * Create a new project with optional file attachments
	 */
	private final ObjectMapper objectMapper;

	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProjectRequestDTO> createProject(@RequestPart("project") String projectJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files) throws IOException {

		ProjectRequestDTO projectRequestDTO = objectMapper.readValue(projectJson, ProjectRequestDTO.class);

		ProjectRequestDTO response = projectService.createProject(projectRequestDTO, files);

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
	
	@GetMapping("/getall-projects")
	public ResponseEntity<List<ProjectResponseDTO>> getAllProjects() {
	    return ResponseEntity.ok(projectService.getAllProjects());
	}
}