package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;

import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
public class UpdateTaskRequestDTO {

    @NotBlank
    private String title;

    private String description;

    private AssigneeType assigneeType;
    private String employeeId;
    private UUID teamId;
    private String department;

    private TaskPriority priority;
    private OffsetDateTime deadlineAt;
    private TaskStatus status;
}
