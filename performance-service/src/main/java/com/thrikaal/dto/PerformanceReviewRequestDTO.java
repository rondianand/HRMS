package com.thrikaal.dto;

import com.thrikaal.enums.PeriodType;
import com.thrikaal.enums.RatingValue;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReviewRequestDTO {

    private String feedback;
    private String strengths;
    private String areasOfImprovement;
    private PeriodType periodType;
    private RatingValue rating;
    private String period;
    private String employeeId;
    private String employeeName;
}