package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(
    name = "teams",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_team_name", columnNames = "name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Team extends AuditableEntity {

    @Id
    @GeneratedValue
    @Column(name = "team_id", columnDefinition = "BINARY(16)", nullable = false, updatable = false)
    private UUID teamId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    // Store only employeeIds (String) – source of truth is user-service
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
        name = "team_members",
        joinColumns = @JoinColumn(name = "team_id")
    )
    @Column(name = "employee_id", nullable = false, length = 60)
    private Set<String> employeeIds = new HashSet<>();

    @Column(name = "active", nullable = false)
    private boolean active = true;
}
