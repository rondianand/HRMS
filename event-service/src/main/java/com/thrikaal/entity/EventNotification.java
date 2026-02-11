package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String message;

    private LocalDateTime createdAt;

    private String title;
    // 🔥 IMPORTANT FOR NAVIGATION
    private Long eventId;
    private LocalDate eventDate;

    private boolean active;

    private String createdBy;
}
