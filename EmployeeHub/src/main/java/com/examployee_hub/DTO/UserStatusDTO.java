package com.examployee_hub.DTO;
 
import java.time.LocalDateTime;
 
import lombok.Data;
 
@Data

public class UserStatusDTO {

    private String employeeId;

    private boolean active;

    private String terminationReason;

    private LocalDateTime terminatedAt;

}

 