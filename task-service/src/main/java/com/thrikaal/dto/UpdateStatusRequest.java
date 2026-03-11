package com.thrikaal.dto;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;

import lombok.Data;

@Data
public class UpdateStatusRequest {
    private TaskStatus status;
    private TaskPriority priority;
    private AssigneeType assigneeType;
}