package com.thrikaal.entity;

import com.thrikaal.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tasks", indexes = { @Index(name = "idx_task_status", columnList = "status"),
		@Index(name = "idx_task_priority", columnList = "priority"),
		@Index(name = "idx_task_assignee_type", columnList = "assignee_type"),
		@Index(name = "idx_task_employee", columnList = "assignee_employee_id"),
		@Index(name = "idx_task_team", columnList = "assignee_team_id"),
		@Index(name = "idx_task_department", columnList = "assignee_department") })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Task extends AuditableEntity {

	@Id
	@GeneratedValue
	@Column(name = "task_id", nullable = false, updatable = false)
	private Long taskId;

	@Column(name = "title", nullable = false, length = 160)
	private String title;

	@Column(name = "description", length = 4000)
	private String description;

	// ----- Assignment -----
	@Enumerated(EnumType.STRING)
	@Column(name = "assignee_type", nullable = false, length = 20)
	private AssigneeType assigneeType;

	// if assigneeType = EMPLOYEE (employeeId is String, from user-service)
	@Column(name = "assignee_employee_id", length = 60)
	private String assigneeEmployeeId;
	
	// ===== User Snapshot Fields =====
	@Column(name = "assignee_employee_name", length = 120)
	private String assigneeEmployeeName;

	@Column(name = "assignee_employee_email", length = 150)
	private String assigneeEmployeeEmail;

	@Column(name = "assignee_department_snapshot", length = 50)
	private String assigneeDepartmentSnapshot;
	
	

	// if assigneeType = TEAM
	@Column(name = "assignee_team_id")
	private Long assigneeTeamId;

	// if assigneeType = DEPARTMENT

	@Column(name = "assignee_department", length = 50)
	private String assigneeDepartment;

	// ----- Priority & SLA -----
	@Enumerated(EnumType.STRING)
	@Column(name = "priority", nullable = false, length = 10)
	private TaskPriority priority;

	// SLA due time computed from createdAt + priority SLA duration
	@Column(name = "sla_due_at", nullable = false)
	private OffsetDateTime slaDueAt;

	// Deadline chosen from UI calendar
	@Column(name = "deadline_at", nullable = false)
	private OffsetDateTime deadlineAt;

    @Column(name = "active", nullable = false)
    private boolean active = true;
    
    private String createdBy;
    
    private int totalTasksCreated;
	// ----- Status -----
	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private TaskStatus status = TaskStatus.PENDING;
}
