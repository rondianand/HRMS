package com.thrikaal.dto;

import com.thrikaal.enums.TaskStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AssignedEmployeeDTO {

    private Long taskId;
    private String employeeId;
    private String employeeName;
    private String employeeEmail;
    private String department;
    private TaskStatus status;
}