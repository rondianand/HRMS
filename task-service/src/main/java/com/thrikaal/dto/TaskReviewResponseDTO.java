package com.thrikaal.dto;

import java.time.OffsetDateTime;

import com.thrikaal.enums.RatingValue;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskReviewResponseDTO {
	private Long reviewId;
	private Long taskId;
	private String employeeId;
	private RatingValue rating;
	private String comments;
	private String reviewedBy;
	private OffsetDateTime createdAt;
	private OffsetDateTime updatedAt;
	private String title;
	private String description;
}