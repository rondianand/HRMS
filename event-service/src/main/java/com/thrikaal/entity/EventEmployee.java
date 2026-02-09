package com.thrikaal.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "event_employees")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class EventEmployee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long eventId;
    private String employeeId; // STRING as you requested
    private String email;
    private String department;
}
