package com.thrikaal.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class SelfTaskDTO {
	
	@NotBlank
    private String title;

    private String description;

    
    private AssigneeType assigneeType;

    @NotNull
    private TaskPriority priority;
    
    
    @NotNull
    private OffsetDateTime deadlineAt;

}
