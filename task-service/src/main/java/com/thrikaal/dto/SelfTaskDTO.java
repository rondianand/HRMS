package com.thrikaal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SelfTaskDTO {
	 @NotBlank(message = "Task title is required")
	    private String title;

	    @NotBlank(message = "Task description is required")
	    private String description;
}