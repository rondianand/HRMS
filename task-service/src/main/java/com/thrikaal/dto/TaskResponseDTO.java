package com.thrikaal.dto;

import com.thrikaal.enums.*;

import jakarta.persistence.Column;
import lombok.*;

import java.time.OffsetDateTime;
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
	private String employeeId;
	private Long teamId;
	private String department;

	private TaskPriority priority;
	private OffsetDateTime slaDueAt;
	private OffsetDateTime deadlineAt;

    private TaskStatus status;
    private String message;
    private int totalTasksCreated;
    

 	private String assigneeEmployeeName;

 	
 	private String assigneeEmployeeEmail;


 	private String assigneeDepartmentSnapshot;

}
