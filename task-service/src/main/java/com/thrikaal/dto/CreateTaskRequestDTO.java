package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreateTaskRequestDTO {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private AssigneeType assigneeType;

    private String employeeId;

    private UUID teamId;

    private String department;

    @NotNull
    private TaskPriority priority;

    @NotNull
    private OffsetDateTime deadlineAt;
    
    private String createdBy;
}