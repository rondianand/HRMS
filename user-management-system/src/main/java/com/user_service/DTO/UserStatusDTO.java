package com.user_service.DTO;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserStatusDTO {
    private String employeeId;
    private boolean active;
    private LocalDateTime terminatedAt;    // from TerminatedEmployee
    private String terminationReason;      // from TerminatedEmployee
}
