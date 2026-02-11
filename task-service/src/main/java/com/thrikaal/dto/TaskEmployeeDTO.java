package com.thrikaal.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TaskEmployeeDTO {

    private String employeeId;
    private String firstName;
    private String lastName;
    private String email;
    private boolean active;
    private String department;
}
