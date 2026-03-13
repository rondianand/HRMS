package com.thrikaal.dto;

import com.thrikaal.enums.RatingValue;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddReviewDto {

    private String employeeId;
    private RatingValue rating;
    private String comments;
}
