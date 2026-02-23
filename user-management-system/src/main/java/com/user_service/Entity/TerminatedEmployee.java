package com.user_service.Entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "terminated_employees")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TerminatedEmployee {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String employeeId;
	private String username;
	private String email;
	private String department;
	private String terminatedBy;
	private String terminationReason;
	private LocalDateTime terminatedAt;
}