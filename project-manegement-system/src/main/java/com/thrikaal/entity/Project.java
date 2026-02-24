package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String projectCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private Long clientId;

    @Column(length = 30)
    private String status;

    @Column(length = 20)
    private String priority;

    private LocalDate startDate;
    private LocalDate endDate;

    private Double budget;

    @Column(length = 10)
    private String currency;

    private Long createdBy;
    private Long projectManagerId;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private Boolean isActive = true;

    @OneToMany(
            mappedBy = "project",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    private List<ProjectDocument> documents = new ArrayList<>();
}