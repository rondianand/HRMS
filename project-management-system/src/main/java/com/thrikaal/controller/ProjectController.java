package com.thrikaal.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.*;
import com.thrikaal.exceptions.UnauthorizedException;
import com.thrikaal.service.ProjectService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Slf4j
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
	@PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ProjectRequestDTO> createProject(@RequestPart("project") String projectJson,
			@RequestPart(value = "files", required = false) List<MultipartFile> files,@AuthenticationPrincipal CurrentUser user) throws IOException {

		validateAuth(user);
		
		ProjectRequestDTO projectRequestDTO = objectMapper.readValue(projectJson, ProjectRequestDTO.class);

		ProjectRequestDTO response = projectService.createProject(projectRequestDTO, files,user.getEmployeeId());

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping("/getall-projects")
	public ResponseEntity<List<ProjectResponseDTO>> getAllProjects() {
		return ResponseEntity.ok(projectService.getAllProjects());
	}
	


	@DeleteMapping("/delete/{projectCode}")
	public ResponseEntity<String> softDeleteProject(@PathVariable String projectCode,@AuthenticationPrincipal CurrentUser user) {
		
		validateAuth(user);
		projectService.softDeleteProject(projectCode,user.getEmployeeId());

		return ResponseEntity.ok("Project deleted successfully");
	}

	@PutMapping("/code/{projectCode}")
	public ResponseEntity<ProjectResponseDTO> updateProject(@PathVariable String projectCode,
			@RequestBody ProjectRequestDTO dto,@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);
		ProjectResponseDTO response = projectService.updateProject(projectCode, dto,user.getEmployeeId());

		return ResponseEntity.ok(response);
	}

	@PatchMapping("/code/{projectCode}")
	public ResponseEntity<ProjectResponseDTO> partialUpdateProject(@PathVariable String projectCode,
			@RequestBody ProjectRequestDTO dto,@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);
		ProjectResponseDTO response = projectService.partialUpdateProject(projectCode, dto,user.getEmployeeId());

		return ResponseEntity.ok(response);
	}
	
	
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedException("Authentication required");
		}
	}
}