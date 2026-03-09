package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "monthly_working_days", uniqueConstraints = { @UniqueConstraint(columnNames = { "year", "month" }) })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyWorkingDays {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private int year;

	private int month;

	private int totalDays;

	private int weekends;

	private int holidays;

	private int workingDays;
}