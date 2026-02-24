package com.thrikaal.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.thrikaal.client.UserFeignClient;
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

	// GET all the Project Managers
	public List<ProjectManagerResponseDTO> fetchProjectManagers() {

		return userFeignClient.getAllProjectManagers();
	}

	// Create a Project
	@Transactional
	public ProjectRequestDTO createProject(ProjectRequestDTO projectRequestDTO, List<MultipartFile> files)
			throws IOException {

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
		project.setCreatedBy(projectRequestDTO.getCreatedBy());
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

		return new ProjectRequestDTO(savedProject.getProjectCode(), savedProject.getName(),
				savedProject.getDescription(), savedProject.getClientId(), savedProject.getStatus(),
				savedProject.getPriority(), savedProject.getStartDate(), savedProject.getEndDate(),
				savedProject.getBudget(), savedProject.getCurrency(), savedProject.getCreatedBy(),
				savedProject.getProjectManagerId(), null);
	}

	public List<ProjectResponseDTO> getAllProjects() {

		List<Project> projects = projectRepository.findAllWithDocuments();

		return projects.stream().map(this::mapToDTO).toList();
	}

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
}