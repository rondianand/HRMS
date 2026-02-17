package com.examployee_hub.DTO;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LeaveBalanceDTO {
	private String employeeId;
	private int totalLeaveBalance;
}