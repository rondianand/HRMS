package com.thrikaal.dto;
import com.thrikaal.enums.RatingValue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
 
@Getter
@Setter
public class AddTaskReviewRequestDTO {
 
    @NotBlank
    private String employeeId; // review for this employee
 
    @NotNull
    private RatingValue rating; // ONE..FIVE
 
    private String comments;
}