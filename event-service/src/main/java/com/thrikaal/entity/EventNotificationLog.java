package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "event_notification_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventNotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long eventNotificationId;

    private String employeeId;

    private boolean readStatus;   // 👈 REQUIRED FIELD

    private LocalDateTime createdAt;
    private Long eventId;

}
