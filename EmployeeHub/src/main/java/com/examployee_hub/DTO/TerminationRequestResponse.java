package com.examployee_hub.DTO;



import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class TerminationRequestResponse {

    private Long requestId;

    private String employeeId;

    private String employeeName;

    private String reason;

    private String status;

    private LocalDateTime createdAt;

    private String requestedBy;   // admin employeeId
    private String requestedByName; // admin employee name

}