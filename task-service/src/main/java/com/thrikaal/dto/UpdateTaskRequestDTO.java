package com.thrikaal.dto;

import com.thrikaal.enums.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateTaskRequestDTO {

	@NotBlank
	private String title;

	private String description;

	private AssigneeType assigneeType;
	private String employeeId;
	private Long teamId;
	private String department;

	private TaskPriority priority;
	private OffsetDateTime deadlineAt;
	private TaskStatus status;
}