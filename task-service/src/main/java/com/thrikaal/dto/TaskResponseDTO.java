package com.thrikaal.dto;

import com.thrikaal.enums.*;

import jakarta.persistence.Column;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TaskResponseDTO {

	private Long taskId;
	private String title;
	private String description;

	private AssigneeType assigneeType;

	private Long teamId;
	private String department;

	private TaskPriority priority;
	private OffsetDateTime slaDueAt;
	private OffsetDateTime deadlineAt;

    private TaskStatus status;
    private String message;
    private int totalTasksCreated;
    

 	
 	
 // 🔥 NEW
    private List<AssignedEmployeeDTO> assignedEmployees;

}
