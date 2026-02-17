package com.thrikaal.dto;

import com.thrikaal.enums.RatingValue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddTaskReviewRequestDTO {

	@NotBlank
	private String employeeId;

	@NotNull
	private RatingValue rating;

	private String comments;
}