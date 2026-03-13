package com.thrikaal.entity;

import com.thrikaal.enums.TaskStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "task_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskAssignment {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(name = "employee_id", nullable = false)
    private String employeeId;

    // Snapshot fields
    private String employeeName;
    private String employeeEmail;
    private String department;

    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    private OffsetDateTime assignedAt;
}