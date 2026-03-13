package com.thrikaal.service;

import com.thrikaal.client.AuditFeignClient;
import com.thrikaal.client.NotificationClient;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.AddReviewDto;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.ReviewResponseDTO;
import com.thrikaal.entity.Project;
import com.thrikaal.entity.ProjectReview;
import com.thrikaal.repo.ProjectRepository;
import com.thrikaal.repo.ProjectReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * ReviewServiceImpl
 *
 * Core service responsible for managing project review operations.
 *
 * Responsibilities:
 * ------------------------------------------------------------ 1. Creating
 * project reviews 2. Fetching all reviews (admin visibility) 3. Fetching
 * employee-specific reviews 4. Triggering notification-service upon review
 * creation
 *
 * Architecture Role:
 * ------------------------------------------------------------ - Acts as domain
 * service for review lifecycle - Integrates with Project Repository for
 * validation - Integrates with Notification Service for cross-service alerts
 *
 * Security: ------------------------------------------------------------ Uses
 * Spring Security context to extract authenticated user information
 * (CurrentUser).
 *
 * Design Characteristics:
 * ------------------------------------------------------------ - Stateless
 * service - DTO-to-Entity mapping - Notification-triggered domain event
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewServiceImpl implements ReviewService {

	private final ProjectRepository projectRepository;
	private final ProjectReviewRepository projectReviewRepository;
	private final NotificationClient notificationClient;
	private final AuditFeignClient auditFeignClient;

	/**
	 * Retrieves currently authenticated user from Spring Security context.
	 *
	 * Ensures: - User is authenticated - Principal is available
	 *
	 * @return CurrentUser object
	 * @throws RuntimeException if authentication is invalid
	 */
	private CurrentUser currentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			// Fail-fast strategy for unauthorized access
			throw new RuntimeException("Unauthorized");
		}
		return (CurrentUser) auth.getPrincipal();
	}

	/**
	 * Creates a new project review.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Extract authenticated employee ID 2. Validate project existence 3. Create
	 * ProjectReview entity 4. Persist review 5. Trigger notification to project
	 * manager
	 *
	 * Business Rule: ------------------------------------------------------------ -
	 * Review is assigned to Project Manager - Reviewer is the authenticated
	 * employee
	 *
	 * @param projectCode  Unique project identifier
	 * @param addReviewDto Review payload
	 * @return ReviewResponseDTO
	 */
	public ReviewResponseDTO createReview(String projectCode, AddReviewDto addReviewDto) {

	    String employeeId = currentUser().getEmployeeId();

	    // Validate project existence before creating review
	    Project project = projectRepository.findByProjectCode(projectCode)
	            .orElseThrow(() -> new RuntimeException("Project Not Found"));

	    ProjectReview review = new ProjectReview();
	    review.setReviewedBy(employeeId);
	    review.setComments(addReviewDto.getComments());
	    review.setEmployeeId(project.getProjectManagerId());
	    review.setProjectCode(projectCode);
	    review.setRating(addReviewDto.getRating());

	    ProjectReview saved = projectReviewRepository.save(review);

	    // ✅ AUDIT LOG
	    try {
	        CurrentUser user = CurrentUser.getCurrentUser();

	        auditFeignClient.logAudit(
	                AuditRequest.builder()
	                        .level("INFO")
	                        .user(user.getEmployeeId())
	                        .role(user.getRole())
	                        .action("CREATE_PROJECT_REVIEW")
	                        .message("Review created for project " + projectCode)
	                        .module("PROJECT_SERVICE")
	                        .entity("ProjectReview")
	                        .entityId(String.valueOf(saved.getReviewId()))
	                        .ipAddress("N/A")
	                        .serviceName("PROJECT_SERVICE")
	                        .details("Rating: " + addReviewDto.getRating())
	                        .build()
	        );

	    } catch (Exception e) {
	        log.warn("Audit logging failed: {}", e.getMessage());
	    }

	    String title = " New Review: " + project.getName();

	    // Trigger cross-service notification to project manager
	    NotificationDto dto = new NotificationDto();
	    dto.setCreatedBy(employeeId);
	    dto.setEmployeeId(saved.getEmployeeId());
	    dto.setMessage(project.getDescription());
	    dto.setTitle(title);

	    notificationClient.createNotificationForServices(dto);

	    return toDto(saved);
	}

	/**
	 * Retrieves all project reviews.
	 *
	 * Intended for administrative visibility.
	 *
	 * @return List of ReviewResponseDTO
	 */
	@Override
	public List<ReviewResponseDTO> getAllReviews() {
		List<ProjectReview> all = projectReviewRepository.findAll();
		return all.stream().map(this::toDto).toList();
	}

	/**
	 * Retrieves reviews assigned to the currently authenticated employee.
	 *
	 * Uses employeeId as filter criteria.
	 *
	 * @return List of ReviewResponseDTO
	 */
	@Override
	public List<ReviewResponseDTO> getMyReviews() {
		String employeeId = currentUser().getEmployeeId();
		List<ProjectReview> all = projectReviewRepository.findByEmployeeId(employeeId);
		return all.stream().map(this::toDto).toList();
	}

	/**
	 * Maps ProjectReview entity to ReviewResponseDTO.
	 *
	 * Performs manual field mapping to avoid exposing entity directly.
	 *
	 * @param projectReview Review entity
	 * @return ReviewResponseDTO
	 */
	private ReviewResponseDTO toDto(ProjectReview projectReview) {
		ReviewResponseDTO dto = new ReviewResponseDTO();

		dto.setComments(projectReview.getComments());
		dto.setReviewedBy(projectReview.getReviewedBy());
		dto.setRating(projectReview.getRating());
		dto.setReviewId(projectReview.getReviewId());
		dto.setCreatedAt(projectReview.getCreatedAt());
		dto.setProjectCode(projectReview.getProjectCode());
		dto.setUpdatedAt(projectReview.getUpdatedAt());
		dto.setEmployeeId(projectReview.getEmployeeId());
		return dto;
	}
}
