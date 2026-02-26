package com.user_service.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.user_service.status.RequestType;

@Entity
@Table(name = "pending_employees")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PendingEmployee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String firstName;
    private String lastName;
    private String password;
    private String role;
    private String employeeId;
    private String phoneNumber;
    private String department;
    private String userType;
    private String designation;
    private String username;
    private String address;
    @Column(nullable = false)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfJoining;

	@Column(nullable = true)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfBirth;
	
	     // optional long explanation of request
	private String status = "PENDING"; // default status

    private String createdByEmail; // ADMIN who created
    private String createdByName; // ADMIN who created
    private LocalDateTime createdAt;
}