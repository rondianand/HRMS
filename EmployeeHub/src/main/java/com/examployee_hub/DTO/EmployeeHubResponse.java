package com.examployee_hub.DTO;
 
import java.time.LocalDate;

import java.time.LocalDateTime;
 
import lombok.Data;
 
@Data

public class EmployeeHubResponse {

    private String employeeId;

    private String username;

    private String department;

    private String email;

    private String phoneNumber;

    private LocalDate dateOfJoining;

    private byte[] profileImage;

    private String locationName;

    private String createdByRole;

	private String createdByName;

    private int totalLeaveBalance;  // aggregated from Leave Service

    private String userType;

    private boolean active;

    private String terminationReason;

    private LocalDateTime terminatedAt;

}

 