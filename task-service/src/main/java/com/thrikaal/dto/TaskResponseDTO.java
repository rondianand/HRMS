package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;

import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class TaskResponseDTO {

    private UUID taskId;
    private String title;
    private String description;

    private AssigneeType assigneeType;
    private String employeeId;
    private UUID teamId;
    private String department;

    private TaskPriority priority;
    private OffsetDateTime slaDueAt;
    private OffsetDateTime deadlineAt;

    private TaskStatus status;
    private String message;
    private int totalTasksCreated;

}
