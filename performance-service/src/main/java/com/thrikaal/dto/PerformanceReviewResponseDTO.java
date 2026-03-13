package com.thrikaal.dto;

import java.time.LocalDateTime;
import com.thrikaal.enums.PeriodType;
import com.thrikaal.enums.RatingValue;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReviewResponseDTO {

    private Long id;
    private String feedback;
    private String strengths;
    private String areasOfImprovement;
    private PeriodType periodType;
    private RatingValue rating;
    private String period;
    private String createdBy;
    private String employeeId;
    private LocalDateTime createdAt;
    private String employeeName;
}