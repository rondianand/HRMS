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
	
	    @NotBlank(message = "Task title is required")
	    private String title;
	
	    private String description;
	
	    @NotNull(message = "Assignee type is required (EMPLOYEE / TEAM / DEPARTMENT)")
	    private AssigneeType assigneeType;
	
	    // Used only when assigneeType = EMPLOYEE
	    private String employeeId;
	
	    // Used only when assigneeType = TEAM
	    private Long teamId;	
	
	    // Used only when assigneeType = DEPARTMENT
	    private String department;
	
	    @NotNull(message = "Task priority is required")
	    private TaskPriority priority;
	
	    @NotNull(message = "Task deadline is required")
	    private OffsetDateTime deadlineAt;
	}