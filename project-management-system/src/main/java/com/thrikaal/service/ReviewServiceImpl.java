package com.thrikaal.service;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.config.CurrentUser;
import com.thrikaal.dto.AddReviewDto;
import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.ReviewResponseDTO;
import com.thrikaal.entity.Project;
import com.thrikaal.entity.ProjectReview;
import com.thrikaal.repo.ProjectRepository;
import com.thrikaal.repo.ProjectReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService{

    private final ProjectRepository projectRepository;
    private final ProjectReviewRepository projectReviewRepository;
    private final NotificationClient notificationClient;

    private CurrentUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new RuntimeException("Unauthorized");
        }
        return (CurrentUser) auth.getPrincipal();
    }


    @Override
    public ReviewResponseDTO createReview(String projectCode,AddReviewDto addReviewDto) {

        String employeeId = currentUser().getEmployeeId();

        Project project=projectRepository.findByProjectCode(projectCode).orElseThrow(() -> new RuntimeException("Project Not Found"));

        ProjectReview review=new ProjectReview();
        review.setReviewedBy(employeeId);
        review.setComments(addReviewDto.getComments());
        review.setEmployeeId(project.getProjectManagerId());
        review.setProjectCode(projectCode);
        review.setRating(addReviewDto.getRating());

        ProjectReview saved = projectReviewRepository.save(review);
        
        String title = " New Review: " + project.getName();

		NotificationDto dto = new NotificationDto();
		dto.setCreatedBy(employeeId);
		dto.setEmployeeId(saved.getEmployeeId());
		dto.setMessage(project.getDescription());
		dto.setTitle(title);
		notificationClient.createNotificationForServices(dto);

        return toDto(saved);
    }

    @Override
    public List<ReviewResponseDTO> getAllReviews() {
        List<ProjectReview> all = projectReviewRepository.findAll();
        return all.stream().map(this::toDto).toList();
    }

    @Override
    public List<ReviewResponseDTO> getMyReviews() {
        String employeeId = currentUser().getEmployeeId();
        List<ProjectReview> all = projectReviewRepository.findByEmployeeId(employeeId);
        return all.stream().map(this::toDto).toList();
    }

    private ReviewResponseDTO toDto(ProjectReview projectReview){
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
