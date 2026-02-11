package com.thrikaal.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class EmployeeNotificationResponseDTO {

    private Long notificationId;
    private String title;
    private String message;
    private Long eventId;
    private LocalDate eventDate;
    private boolean readStatus;
    private LocalDateTime createdAt;
}
