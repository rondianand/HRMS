package com.thrikaal.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.dto.*;
import com.thrikaal.service.ProjectService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
public class ProjectController {

	private final ProjectService projectService;

	private final ObjectMapper objectMapper;

	@GetMapping("/project-managers")
	public ResponseEntity<List<ProjectManagerResponseDTO>> getPMs() {

		return ResponseEntity.ok(projectService.fetchProjectManagers());
	}

	/**
	 * Create a new project with optional file attachments
	 */
	@PreAuthorize("hasRole('SUPER_ADMIN')")
	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProjectRequestDTO> createProject(@RequestPart("project") String projectJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files) throws IOException {

		ProjectRequestDTO projectRequestDTO = objectMapper.readValue(projectJson, ProjectRequestDTO.class);

		ProjectRequestDTO response = projectService.createProject(projectRequestDTO, files);

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@PreAuthorize("hasRole('SUPER_ADMIN')")
	@GetMapping("/getall-projects")
	public ResponseEntity<List<ProjectResponseDTO>> getAllProjects() {
		return ResponseEntity.ok(projectService.getAllProjects());
	}

	@PreAuthorize("hasRole('SUPER_ADMIN')")
	@DeleteMapping("/delete/{projectCode}")
	public ResponseEntity<String> softDeleteProject(@PathVariable String projectCode) {

		projectService.softDeleteProject(projectCode);

		return ResponseEntity.ok("Project deleted successfully");
	}

	@PreAuthorize("hasRole('SUPER_ADMIN')")
	@PutMapping("/update/{projectCode}")
	public ResponseEntity<ProjectResponseDTO> updateProject(@PathVariable String projectCode,
			@RequestBody ProjectRequestDTO dto) {

		ProjectResponseDTO response = projectService.updateProject(projectCode, dto);

		return ResponseEntity.ok(response);
	}

	@PreAuthorize("hasRole('SUPER_ADMIN')")
	@PatchMapping("/update/{projectCode}")
	public ResponseEntity<ProjectResponseDTO> partialUpdateProject(@PathVariable String projectCode,
			@RequestBody ProjectRequestDTO dto) {

		ProjectResponseDTO response = projectService.partialUpdateProject(projectCode, dto);

		return ResponseEntity.ok(response);
	}
	
	@PreAuthorize("hasRole('PROJECT_MANAGER')")
	@GetMapping("/manager")
	public List<ProjectResponseDTO> getProjectsByManagerId() {
	    return projectService.getProjectsByManagerId();
	}
}