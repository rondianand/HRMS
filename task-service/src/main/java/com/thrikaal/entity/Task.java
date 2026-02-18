package com.thrikaal.entity;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "tasks",
    indexes = {
        @Index(name = "idx_task_status", columnList = "status"),
        @Index(name = "idx_task_priority", columnList = "priority"),
        @Index(name = "idx_task_assignee_type", columnList = "assignee_type"),
        @Index(name = "idx_task_employee", columnList = "assignee_employee_id"),
        @Index(name = "idx_task_team", columnList = "assignee_team_id"),
        @Index(name = "idx_task_department", columnList = "assignee_department")
    }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Task extends AuditableEntity {

    @Id
    @GeneratedValue
    @Column(name = "task_id", nullable = false, updatable = false)
    private UUID taskId;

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

    // if assigneeType = TEAM
    @Column(name = "assignee_team_id")
    private UUID assigneeTeamId;

    // if assigneeType = DEPARTMENT
  
    @Column(name = "assignee_department", length = 20)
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

    // ----- Status -----
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TaskStatus status = TaskStatus.PENDING;

    @Column(name = "active", nullable = false)
    private boolean active = true;
    
    private String createdBy;
    
    private int totalTasksCreated;
}
