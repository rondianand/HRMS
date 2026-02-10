package com.user_service.Entity;



import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "terminated_employees")
@Getter
@Setter
public class TerminatedEmployee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeId;
    private String username;
    private String email;
    private String department;

    private String terminatedBy; // admin's employeeId
      // from TerminatedEmployee
    private String terminationReason;
   
    private LocalDateTime terminatedAt;
}
