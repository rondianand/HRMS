package com.thrikaal.dto;


import com.thrikaal.enums.RatingValue;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReviewResponseDTO {

    private Long reviewId;
    private String projectCode;
    private String employeeId;
    private RatingValue rating;
    private String comments;
    private String reviewedBy;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

}
