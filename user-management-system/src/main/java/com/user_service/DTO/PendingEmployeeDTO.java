package com.user_service.DTO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PendingEmployeeDTO {
    private String employeeId;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private String userType;
    private String department;
    private String createdByEmail;
    private String createdByName;
    private LocalDateTime createdAt;
}