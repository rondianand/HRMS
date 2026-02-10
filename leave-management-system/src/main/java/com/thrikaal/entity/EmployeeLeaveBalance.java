package com.thrikaal.entity;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeLeaveBalance {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String employeeId;
	private int casualLeaveBalance;
	private int sickLeaveBalance;
	private LocalDate lastCasualAccruedDate;
	private LocalDate lastSickAccruedDate;

	public EmployeeLeaveBalance(String employeeId, int casualLeaveBalance, int sickLeaveBalance,
			LocalDate dateOfJoining) {
		this.employeeId = employeeId;
		this.casualLeaveBalance = casualLeaveBalance;
		this.sickLeaveBalance = sickLeaveBalance;
		this.lastCasualAccruedDate = dateOfJoining;
		this.lastSickAccruedDate = dateOfJoining;
	}

}