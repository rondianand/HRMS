package com.thrikaal.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskPriority;
import com.thrikaal.enums.TaskStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "self_tasks")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class SelfTask extends AuditableEntity {

	@Id
	@GeneratedValue
	@Column(name = "task_id", nullable = false, updatable = false)
	private UUID taskId;

	@Column(name = "title", nullable = false, length = 160)
	private String title;

	@Column(name = "description", length = 4000)
	private String description;

	@Column(name = "employee_id")
	private String employeeId;

	@Column(name = "active", nullable = false)
	private boolean active = true;
}
