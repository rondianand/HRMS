package com.thrikaal.entity;


import com.thrikaal.enums.NotificationPriority;
import com.thrikaal.enums.TargetSelection;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String message;

    private LocalDateTime createdAt;

    private String title;
    private boolean active;

    @Enumerated(EnumType.STRING)
    private TargetSelection targetSelection;

    @Enumerated(EnumType.STRING)
    private NotificationPriority priority;

    /**
     * Used only when targetSelection = TARGET
     */
    @ElementCollection
    @CollectionTable(name = "notification_targets", joinColumns = @JoinColumn(name = "notification_id"))
    @Column(name = "employee_id")
    private List<String> targetEmployeeIds;

    private String createdBy;
}
