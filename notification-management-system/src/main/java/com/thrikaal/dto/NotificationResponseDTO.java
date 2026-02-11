package com.thrikaal.dto;


import com.thrikaal.enums.NotificationPriority;
import com.thrikaal.enums.TargetSelection;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class NotificationResponseDTO {

    private Long id;
    private String title;
    private String message;

    private NotificationPriority priority;
    private TargetSelection targetSelection;

    private boolean active;
    private LocalDateTime createdAt;

    private long employeeCount;   // 🔥 derived from logs
}
