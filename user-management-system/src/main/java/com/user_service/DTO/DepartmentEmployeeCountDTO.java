package com.user_service.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class DepartmentEmployeeCountDTO {

    private String department;
    private Long employeeCount;
}
