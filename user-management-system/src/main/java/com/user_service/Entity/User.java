package com.user_service.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(unique = true, nullable = false)
	private String email;

	private String firstName;
	private String lastName;

	@Column(nullable = false)
	private String password;

	// 🔐 Security Role
	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "role_id")
	private Role role;

	// 👩‍💼 HR Mapping
	@ManyToOne
	@JoinColumn(name = "hr_id")
	private User hr;

	// 🧾 Audit
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "created_by")
	private User createdBy;

	@Column(unique = true, nullable = false)
	private String employeeId;

	@Column(nullable = false)
	private boolean active = true;

	private String phoneNumber;
	private String address;

	// 🏢 Organization
	private String department;

	// 🧑‍💼 Business info
	private String userType;
	private String username;
	private String designation;

	// 📅 HR
	@Column(nullable = false)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfJoining;

	@Column(nullable = true)
	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
	private LocalDate dateOfBirth;

	// 🖼 Profile image
	@Lob
	@Column(columnDefinition = "LONGBLOB")
	private byte[] profileImage;

	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;
	
	private boolean active=true;
}
