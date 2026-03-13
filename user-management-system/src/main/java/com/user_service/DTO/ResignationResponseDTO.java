package com.user_service.DTO;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class ResignationResponseDTO {

    private Long id;

    private String employeeId;

    private LocalDate resignationDate;

    private LocalDate lastWorkingDate;
    
    private String approvedBy;
    
    private String approvedByName;
    
    private String approvedByEmail;

    private String noticePeriod;

    private String reason;

    private String detailedReason;

    private String contactEmail;

    private String contactPhone;

    private String status;

    private LocalDateTime createdAt;
}