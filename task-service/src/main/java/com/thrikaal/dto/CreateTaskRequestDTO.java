package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTaskRequestDTO {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private AssigneeType assigneeType;

    // Used only when assigneeType = EMPLOYEE
    private String employeeId;

    // Used only when assigneeType = TEAM
    private Long teamId;

    // Used only when assigneeType = DEPARTMENT
    private String department;

    @NotNull
    private TaskPriority priority;

    @NotNull
    private OffsetDateTime deadlineAt;
}