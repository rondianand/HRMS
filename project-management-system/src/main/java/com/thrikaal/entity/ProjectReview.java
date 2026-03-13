package com.thrikaal.entity;

import com.thrikaal.enums.RatingValue;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "reviews")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ProjectReview {

    @Id
    @GeneratedValue
    @Column(name = "review_id", nullable = false, updatable = false)
    private Long reviewId;

    @Column(name = "project_code", nullable = false)
    private String projectCode;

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
