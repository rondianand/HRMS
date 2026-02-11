package com.thrikaal.entity;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.thrikaal.enums.RatingValue;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
 
@Entity
@Table(
    name = "task_reviews",
    uniqueConstraints = {
        // One reviewer can review one employee for a task only once
        @UniqueConstraint(name = "uk_task_employee_reviewer",
                columnNames = {"task_id", "employee_id", "reviewed_by"})
    },
    indexes = {
        @Index(name = "idx_task_reviews_task", columnList = "task_id"),
        @Index(name = "idx_task_reviews_employee", columnList = "employee_id")
    }
)
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class TaskReview {
 
    @Id
    @GeneratedValue
    @Column(name = "review_id", columnDefinition = "BINARY(16)", nullable = false, updatable = false)
    private UUID reviewId;
 
    @Column(name = "task_id", columnDefinition = "BINARY(16)", nullable = false)
    private UUID taskId;
 
    @Column(name = "employee_id", nullable = false, length = 60)
    private String employeeId;
 
    @Enumerated(EnumType.STRING)
    @Column(name = "rating", nullable = false, length = 10)
    private RatingValue rating;
 
 
    @Column(name = "comments", length = 2000)
    private String comments;
 
    @Column(name = "reviewed_by", nullable = false, length = 60)
    private String reviewedBy; // from gateway header employeeId
 
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
 
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
 
    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }
 
    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }
}