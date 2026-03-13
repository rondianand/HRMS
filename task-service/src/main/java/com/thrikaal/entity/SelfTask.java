package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "self_tasks")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SelfTask extends AuditableEntity {

	@Id
	@GeneratedValue
	@Column(name = "task_id", nullable = false, updatable = false)
	private Long taskId;

	@Column(name = "title", nullable = false, length = 160)
	private String title;

	@Column(name = "description", length = 4000)
	private String description;

	@Column(name = "employee_id")
	private String employeeId;

	@Column(name = "active", nullable = false)
	private boolean active = true;
}