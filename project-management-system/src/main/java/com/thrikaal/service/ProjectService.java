package com.thrikaal.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.client.UserFeignClient;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.ProjectDocumentDTO;
import com.thrikaal.dto.ProjectManagerResponseDTO;
import com.thrikaal.dto.ProjectRequestDTO;
import com.thrikaal.dto.ProjectResponseDTO;
import com.thrikaal.entity.Project;
import com.thrikaal.entity.ProjectDocument;
import com.thrikaal.repo.ProjectDocumentRepository;
import com.thrikaal.repo.ProjectRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProjectService {

	private final UserFeignClient userFeignClient;

	private final ProjectRepository projectRepository;

	private final ProjectDocumentRepository documentRepository;

	private final FileStorageService fileStorageService;
	
	private final NotificationClient notificationClient;

	/**
	 * Retrieves the currently authenticated user from the security context.
	 *
	 * @return authenticated CurrentUser
	 * @throws RuntimeException if the user is not authenticated
	 */
	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	/**
	 * ************GET ALL PROJECT MANAGERS*************
	 * 
	 * @return
	 */
	public List<ProjectManagerResponseDTO> fetchProjectManagers() {

		return userFeignClient.getAllProjectManagers();
	}

	/**
	 * ************************CREATE A PROJECT************************
	 * 
	 * @param projectRequestDTO
	 * @param files
	 * @return
	 * @throws IOException
	 */
	@Transactional
	public ProjectRequestDTO createProject(ProjectRequestDTO projectRequestDTO, List<MultipartFile> files)
			throws IOException {

		String employeeId = currentUser().getEmployeeId();

		// Build project entity
		Project project = new Project();

		project.setName(projectRequestDTO.getName());
		project.setDescription(projectRequestDTO.getDescription());
		project.setClientId(projectRequestDTO.getClientId());
		project.setStatus(projectRequestDTO.getStatus());
		project.setPriority(projectRequestDTO.getPriority());
		project.setStartDate(projectRequestDTO.getStartDate());
		project.setEndDate(projectRequestDTO.getEndDate());
		project.setBudget(projectRequestDTO.getBudget());
		project.setCurrency(projectRequestDTO.getCurrency());
		project.setCreatedBy(employeeId);
		project.setProjectManagerId(projectRequestDTO.getProjectManagerId());
		project.setCreatedAt(LocalDateTime.now());
		project.setUpdatedAt(LocalDateTime.now());
		project.setIsActive(true);

		// 1️) Save first → MySQL generates ID
		Project savedProject = projectRepository.save(project);

		// 2️) Generate ServiceNow-style number
		String number = String.format("PROJ%07d", savedProject.getId());
		savedProject.setProjectCode(number);

		// 3️) Update ticket number
		projectRepository.save(savedProject);

		// Handle file attachments if provided
		if (files != null && !files.isEmpty()) {

			List<ProjectDocument> documents = files.stream().map(file -> {
				try {

					String storedPath = fileStorageService.storeFile(file);

					ProjectDocument document = ProjectDocument.builder().project(project)
							.fileName(file.getOriginalFilename()).fileType(file.getContentType()).filePath(storedPath)
							.fileSize(file.getSize()).uploadedBy(projectRequestDTO.getCreatedBy())
							.uploadedAt(LocalDateTime.now()).isActive(true).build();

					return document;

				} catch (IOException e) {
					e.printStackTrace();
					return null;
				}
			}).filter(Objects::nonNull).collect(Collectors.toList());

			documentRepository.saveAll(documents);
		}
		
		String title = " New Project Assigned: " + projectRequestDTO.getName();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(employeeId);
		dto.setEmployeeId(projectRequestDTO.getProjectManagerId());
		dto.setMessage(projectRequestDTO.getDescription());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);

		return new ProjectRequestDTO(savedProject.getProjectCode(), savedProject.getName(),
				savedProject.getDescription(), savedProject.getClientId(), savedProject.getStatus(),
				savedProject.getPriority(), savedProject.getStartDate(), savedProject.getEndDate(),
				savedProject.getBudget(), savedProject.getCurrency(), savedProject.getCreatedBy(),
				savedProject.getProjectManagerId(), null);
	}

	/**
	 * ***********GET ALL THE ACTIVE PROJECTS LIST***********
	 * 
	 * @return
	 */
	public List<ProjectResponseDTO> getAllProjects() {

		List<Project> projects = projectRepository.findAllActiveWithDocuments();

		return projects.stream().map(this::mapToDTO).toList();
	}

	/**
	 * ******************DELETE PROJECT BY PROJECT CODE******************
	 * 
	 * @param projectCode
	 */
	@Transactional
	public void softDeleteProject(String projectCode) {
		
		String employeeId = currentUser().getEmployeeId();

		Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
				.orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

		project.setIsActive(false);
		
		String title = " Project Deleted: " + project.getName();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(employeeId);
		dto.setEmployeeId(project.getProjectManagerId());
		dto.setMessage(project.getDescription());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);
	}

	@Transactional
	public ProjectResponseDTO updateProject(String projectCode, ProjectRequestDTO dto) {
		
		String employeeId = currentUser().getEmployeeId();

		Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
				.orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

		// Update fields
		project.setName(dto.getName());
		project.setDescription(dto.getDescription());
		project.setClientId(dto.getClientId());
		project.setStatus(dto.getStatus());
		project.setPriority(dto.getPriority());
		project.setStartDate(dto.getStartDate());
		project.setEndDate(dto.getEndDate());
		project.setBudget(dto.getBudget());
		project.setCurrency(dto.getCurrency());
		project.setProjectManagerId(dto.getProjectManagerId());

		// No save() required (JPA dirty checking)
		
		String title = " Project Updated: " + dto.getName();

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(employeeId);
		dto2.setEmployeeId(dto.getProjectManagerId());
		dto2.setMessage(dto.getDescription());
		dto2.setTitle(title);
		notificationClient.createNotificationForServices(dto2);

		return mapToDTO(project);
	}

	@Transactional
	public ProjectResponseDTO partialUpdateProject(String projectCode, ProjectRequestDTO dto) {
		
		String employeeId = currentUser().getEmployeeId();

		Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
				.orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

		// Update only non-null fields

		updateIfNotNull(project, dto);
		
		String title = " Project Partially Updated: " + dto.getName();

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(employeeId);
		dto2.setEmployeeId(dto.getProjectManagerId());
		dto2.setMessage(dto.getDescription());
		dto2.setTitle(title);
		notificationClient.createNotificationForServices(dto2);
		
		return mapToDTO(project);
	}
	
	public List<ProjectResponseDTO> getProjectsByManagerId() {
		String projectManagerId = currentUser().getEmployeeId();
		
	    List<Project> projects = projectRepository
	            .findLatestProjectsByManager(projectManagerId);

	    return projects.stream()
	            .map(this::mapToDTO)
	            .toList();
	}

	/**
	 * ****************HELPER METHODS****************
	 * 
	 * @param project
	 * @return
	 */
	private ProjectResponseDTO mapToDTO(Project project) {

		List<ProjectDocumentDTO> documentDTOs = project.getDocuments().stream()
				.map(doc -> ProjectDocumentDTO.builder().id(doc.getId()).fileName(doc.getFileName())
						.fileType(doc.getFileType()).filePath(doc.getFilePath()).fileSize(doc.getFileSize())
						.uploadedBy(doc.getUploadedBy()).uploadedAt(doc.getUploadedAt()).isActive(doc.getIsActive())
						.build())
				.toList();

		ProjectResponseDTO dto = new ProjectResponseDTO();

		dto.setProjectCode(project.getProjectCode());
		dto.setName(project.getName());
		dto.setDescription(project.getDescription());
		dto.setClientId(project.getClientId());
		dto.setStatus(project.getStatus());
		dto.setPriority(project.getPriority());
		dto.setStartDate(project.getStartDate());
		dto.setEndDate(project.getEndDate());
		dto.setBudget(project.getBudget());
		dto.setCurrency(project.getCurrency());
		dto.setCreatedBy(project.getCreatedBy());
		dto.setProjectManagerId(project.getProjectManagerId());
		dto.setDocuments(documentDTOs);

		return dto;
	}

	private void updateIfNotNull(Project project, ProjectRequestDTO dto) {
		Optional.ofNullable(dto.getName()).ifPresent(project::setName);
		Optional.ofNullable(dto.getDescription()).ifPresent(project::setDescription);
		Optional.ofNullable(dto.getClientId()).ifPresent(project::setClientId);
		Optional.ofNullable(dto.getStatus()).ifPresent(project::setStatus);
		Optional.ofNullable(dto.getPriority()).ifPresent(project::setPriority);
		Optional.ofNullable(dto.getStartDate()).ifPresent(project::setStartDate);
		Optional.ofNullable(dto.getEndDate()).ifPresent(project::setEndDate);
		Optional.ofNullable(dto.getBudget()).ifPresent(project::setBudget);
		Optional.ofNullable(dto.getCurrency()).ifPresent(project::setCurrency);
		Optional.ofNullable(dto.getProjectManagerId()).ifPresent(project::setProjectManagerId);
	}
}