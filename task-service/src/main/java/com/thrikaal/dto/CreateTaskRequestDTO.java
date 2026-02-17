package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Setter
public class CreateTaskRequestDTO {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private AssigneeType assigneeType;

    // EMPLOYEE
    private String employeeId;

    // TEAM
    private UUID teamId;

    // DEPARTMENT
    private String department;

    @NotNull
    private TaskPriority priority;

    @NotNull
    private OffsetDateTime deadlineAt;
    
    private String createdBy;
}
