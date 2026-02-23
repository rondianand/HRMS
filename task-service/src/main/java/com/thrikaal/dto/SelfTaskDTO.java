package com.thrikaal.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SelfTaskDTO {
	@NotBlank
	private String title;
	private String description;
}