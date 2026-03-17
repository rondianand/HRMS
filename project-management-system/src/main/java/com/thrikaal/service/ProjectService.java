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
     * Safely retrieves the currently authenticated user's employeeId from SecurityContext.
     * Handles cases where principal may be a String or CurrentUser object.
     */
    private String currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("Unauthorized");
        }

        Object principal = auth.getPrincipal();

        if (principal instanceof String) {
            return (String) principal; // your current setup
        }

        if (principal instanceof CurrentUser user) {
            return user.getEmployeeId(); // if you later store CurrentUser
        }

        throw new RuntimeException("Invalid principal type: " + principal.getClass());
    }

    /**
     * ************GET ALL PROJECT MANAGERS*************
     */
    public List<ProjectManagerResponseDTO> fetchProjectManagers() {
        return userFeignClient.getAllProjectManagers();
    }

    /**
     * ************************CREATE A PROJECT************************
     */
    @Transactional
    public ProjectRequestDTO createProject(ProjectRequestDTO projectRequestDTO, List<MultipartFile> files)
            throws IOException {

        String employeeId = currentUserId();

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

        Project savedProject = projectRepository.save(project);

        // Generate project code
        String number = String.format("PROJ%07d", savedProject.getId());
        savedProject.setProjectCode(number);
        projectRepository.save(savedProject);

        // Handle file attachments
        if (files != null && !files.isEmpty()) {
            List<ProjectDocument> documents = files.stream().map(file -> {
                try {
                    String storedPath = fileStorageService.storeFile(file);
                    return ProjectDocument.builder()
                            .project(savedProject)
                            .fileName(file.getOriginalFilename())
                            .fileType(file.getContentType())
                            .filePath(storedPath)
                            .fileSize(file.getSize())
                            .uploadedBy(employeeId)
                            .uploadedAt(LocalDateTime.now())
                            .isActive(true)
                            .build();
                } catch (IOException e) {
                    e.printStackTrace();
                    return null;
                }
            }).filter(Objects::nonNull).collect(Collectors.toList());

            documentRepository.saveAll(documents);
        }

        // Notify project manager
        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(employeeId);
        notification.setEmployeeId(projectRequestDTO.getProjectManagerId());
        notification.setMessage(projectRequestDTO.getDescription());
        notification.setTitle("New Project Assigned: " + projectRequestDTO.getName());
        notificationClient.createNotificationForServices(notification);

        return new ProjectRequestDTO(
                savedProject.getProjectCode(),
                savedProject.getName(),
                savedProject.getDescription(),
                savedProject.getClientId(),
                savedProject.getStatus(),
                savedProject.getPriority(),
                savedProject.getStartDate(),
                savedProject.getEndDate(),
                savedProject.getBudget(),
                savedProject.getCurrency(),
                savedProject.getCreatedBy(),
                savedProject.getProjectManagerId(),
                null
        );
    }

    /**
     * ***********GET ALL ACTIVE PROJECTS***********
     */
    public List<ProjectResponseDTO> getAllProjects() {
        List<Project> projects = projectRepository.findAllActiveWithDocuments();
        return projects.stream().map(this::mapToDTO).toList();
    }

    /**
     * ******************SOFT DELETE PROJECT******************
     */
    @Transactional
    public void softDeleteProject(String projectCode) {
        String employeeId = currentUserId();

        Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
                .orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

        project.setIsActive(false);

        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(employeeId);
        notification.setEmployeeId(project.getProjectManagerId());
        notification.setMessage(project.getDescription());
        notification.setTitle("Project Deleted: " + project.getName());
        notificationClient.createNotificationForServices(notification);
    }

    @Transactional
    public ProjectResponseDTO updateProject(String projectCode, ProjectRequestDTO dto) {
        String employeeId = currentUserId();

        Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
                .orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

        // Update all fields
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

        // Notify
        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(employeeId);
        notification.setEmployeeId(dto.getProjectManagerId());
        notification.setMessage(dto.getDescription());
        notification.setTitle("Project Updated: " + dto.getName());
        notificationClient.createNotificationForServices(notification);

        return mapToDTO(project);
    }

    @Transactional
    public ProjectResponseDTO partialUpdateProject(String projectCode, ProjectRequestDTO dto) {
        String employeeId = currentUserId();

        Project project = projectRepository.findByProjectCodeAndIsActiveTrue(projectCode)
                .orElseThrow(() -> new RuntimeException("Project not found or already deleted"));

        updateIfNotNull(project, dto);

        NotificationDto notification = new NotificationDto();
        notification.setCreatedBy(employeeId);
        notification.setEmployeeId(dto.getProjectManagerId());
        notification.setMessage(dto.getDescription());
        notification.setTitle("Project Partially Updated: " + dto.getName());
        notificationClient.createNotificationForServices(notification);

        return mapToDTO(project);
    }

    /**
     * Get projects of currently logged-in project manager
     */
    public List<ProjectResponseDTO> getProjectsByManagerId() {
        String projectManagerId = currentUserId();
        List<Project> projects = projectRepository.findLatestProjectsByManager(projectManagerId);
        return projects.stream().map(this::mapToDTO).toList();
    }

    /**
     * ****************HELPER METHODS****************
     */
    private ProjectResponseDTO mapToDTO(Project project) {
        List<ProjectDocumentDTO> documentDTOs = project.getDocuments().stream()
                .map(doc -> ProjectDocumentDTO.builder()
                        .id(doc.getId())
                        .fileName(doc.getFileName())
                        .fileType(doc.getFileType())
                        .filePath(doc.getFilePath())
                        .fileSize(doc.getFileSize())
                        .uploadedBy(doc.getUploadedBy())
                        .uploadedAt(doc.getUploadedAt())
                        .isActive(doc.getIsActive())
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