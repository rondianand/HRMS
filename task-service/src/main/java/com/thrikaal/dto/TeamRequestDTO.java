package com.thrikaal.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeamRequestDTO {

	@NotBlank(message = "name must not be null")
	private String name;

	@NotNull
	@Size(min = 1, message = "At least one employeeId is required")
	private Set<@NotBlank String> employeeIds;
}