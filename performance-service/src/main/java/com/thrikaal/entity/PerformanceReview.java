package com.thrikaal.entity;

import java.time.LocalDateTime;

import com.thrikaal.enums.PeriodType;
import com.thrikaal.enums.RatingValue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "performance_review")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PerformanceReview {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 1000)
	private String feedback;

	@Column(length = 500)
	private String strengths;

	@Column(length = 500)
	private String areasOfImprovement;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private PeriodType periodType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private RatingValue rating; 

	@Column(nullable = false)
	private String period;

	@Column(nullable = false)
	private String createdBy; // manager / admin

	@Column(nullable = false)
	private String employeeId; // employee being reviewed
	
	@Column(nullable = false)
	private String employeeName;

	private LocalDateTime createdAt = LocalDateTime.now();
}