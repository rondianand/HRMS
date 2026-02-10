package com.examployee_hub.DTO;
 
import lombok.Data;
 
@Data
public class LeaveBalanceDTO {
    private String employeeId;  // added to match the employee
    private int totalLeaveBalance;
}
 
 