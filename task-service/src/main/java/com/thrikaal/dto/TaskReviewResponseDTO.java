package com.thrikaal.dto;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.thrikaal.enums.RatingValue;

import lombok.Builder;
import lombok.Getter;
 
@Getter
@Builder
public class TaskReviewResponseDTO {
    private UUID reviewId;
    private UUID taskId;
    private String employeeId;
    private RatingValue rating;
    private String comments;
    private String reviewedBy;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
}