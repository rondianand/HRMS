
package com.thrikaal.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveRequest {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long leaveId;

	private String employeeId;
	private String category;
	private LocalDate startDate;
	private LocalDate endDate;
	private String reason;
	private String status;
	private String duration;
	private LocalDateTime appliedDate;

	@Lob
	@Column(columnDefinition = "LONGBLOB") // <- this is important for large files
	private byte[] attachment;

}
