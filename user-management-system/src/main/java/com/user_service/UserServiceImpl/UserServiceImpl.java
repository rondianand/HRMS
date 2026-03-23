package com.user_service.UserServiceImpl;

import com.user_service.DTO.*;

import com.user_service.Entity.*;
import com.user_service.Repo.*;

import com.user_service.Mapp.UserMap;
import com.user_service.Service.UserService;
import com.user_service.config.JwtUtil;
import com.user_service.exception.*;
import com.user_service.exception.AuthenticationServiceException;
import com.user_service.feignclient.AuditFeignClient;
import com.user_service.feignclient.NotificationClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {
	private final UserRepository userRepository;

	private final PendingEmployeeRepository pendingEmployeeRepository;

	private final RoleRepository roleRepository;

	private final UserMap userMapper;

	private final PasswordEncoder passwordEncoder;

	private final AuthenticationManager authenticationManager;

	private final JwtUtil jwtUtil;

	private final AuditFeignClient auditFeignClient;

	private final TerminatedEmployeeRepository terminatedEmployeeRepository;

	private final NotificationClient notificationClient;

	private final List<String> ADMIN_TIERS = List.of("ADMIN", "PROJECT_MANAGER", "HR", "OPERATIONAL_MANAGER",
			"SECURITY_ADMIN");

	/** ========================= REGISTER ========================= */
	/**
	 * Purpose: This method handles user registration based on role-based hierarchy
	 * rules. - SUPER_ADMIN can directly create high-level roles. - ADMIN can only
	 * create EMPLOYEE (stored in pending table first). - Ensures uniqueness of
	 * email and employeeId. - Applies security validation using authenticated
	 * creator from SecurityContext. - Uses transaction management to ensure data
	 * consistency.
	 */
	@Override
	@Transactional
	public UserResponseDTO register(UserRegisterRequestDTO request, MultipartFile image) {

		/* Get authenticated user (creator) email from JWT Security Context */
		String creatorEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		/* Fetch creator details from database */
		User creator = userRepository.findByEmail(creatorEmail)
				.orElseThrow(() -> new UserNotFoundException("Creator not found with email: " + creatorEmail));

		/* Get creator role and target role (requested role) */
		String creatorRole = creator.getRole().getName();
		String targetRole = request.getRole().toUpperCase();

		/* ================= ROLE-BASED CREATION VALIDATION ================= */
		/* ADMIN can only create EMPLOYEE */
		if ("ADMIN".equalsIgnoreCase(creatorRole) && !"EMPLOYEE".equalsIgnoreCase(targetRole)) {
			throw new AuthenticationServiceException("ADMIN can create only EMPLOYEE");
			/* SUPER_ADMIN can create specific higher-level roles only */
		} else if ("SUPER_ADMIN".equalsIgnoreCase(creatorRole) && !List
				.of("ADMIN", "HR", "OPERATIONAL_MANAGER", "PROJECT_MANAGER", "SECURITY_ADMIN").contains(targetRole)) {
			throw new AuthenticationServiceException(
					"SUPER_ADMIN can create only ADMIN, HR, OPERATIONAL_MANAGER, SECURITY_ADMIN");
		}
		/** Role-based creation rules */
		if ("ADMIN".equalsIgnoreCase(creatorRole)) {
			if (!List.of("EMPLOYEE").contains(targetRole)) {
				throw new AuthenticationServiceException("ADMIN can create only EMPLOYEE");
			}
		} else if ("SUPER_ADMIN".equalsIgnoreCase(creatorRole)) {
			if (!List.of("ADMIN", "HR", "OPERATIONAL_MANAGER", "PROJECT_MANAGER", "SECURITY_ADMIN")
					.contains(targetRole)) {
				throw new AuthenticationServiceException(
						"SUPER_ADMIN can create only ADMIN, HR, OPERATIONAL_MANAGER, SECURITY_ADMIN");
			}
		} else {
			throw new AuthenticationServiceException("Permission denied");
		}

		// ================= UNIQUENESS VALIDATION =================
		// Ensure email and employeeId are unique in system
		if (userRepository.existsByEmail(request.getEmail())
				|| userRepository.existsByEmployeeId(request.getEmployeeId())
				|| pendingEmployeeRepository.existsByEmail(request.getEmail())
				|| pendingEmployeeRepository.existsByEmployeeId(request.getEmployeeId())) {
			throw new RuntimeException("Email or EmployeeId already exists in pending approvals");
		}

		/** ================= ADMIN FLOW ================= */
		/* If creator is ADMIN → save data into PendingEmployee table */
		/* Super Admin must approve before actual user creation */
		if ("ADMIN".equalsIgnoreCase(creatorRole)) {
			/* Date of Joining is mandatory for employee creation */
			if (request.getDateOfJoining() == null) {
				throw new RuntimeException("Date of Joining is required");
			}
			/* Create PendingEmployee entity */
			PendingEmployee pending = new PendingEmployee();
			pending.setEmail(request.getEmail());
			pending.setFirstName(request.getFirstName());
			pending.setLastName(request.getLastName());
			pending.setPassword(request.getPassword());
			pending.setRole(targetRole);
			pending.setEmployeeId(request.getEmployeeId());
			pending.setPhoneNumber(request.getPhoneNumber());
			pending.setDepartment(request.getDepartment());
			pending.setUserType(request.getUserType());
			pending.setDesignation(request.getDesignation());
			pending.setAddress(request.getAddress());
			try {
				pending.setProfileImage(image != null ? image.getBytes() : null);
			} catch (IOException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			pending.setDateOfJoining(request.getDateOfJoining()); // Required field
			pending.setDateOfBirth(request.getDateOfBirth()); // Optional but safe
			pending.setCreatedByEmail(creator.getEmail());
			pending.setCreatedAt(LocalDateTime.now());

			/* If username not provided → auto-generate from first & last name */
			pending.setUsername(request.getUsername() != null ? request.getUsername()
					: request.getFirstName() + " " + request.getLastName());

			/* Save to pending table */
			pendingEmployeeRepository.save(pending);
			try {
				auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(creator.getEmployeeId()) // WHO
						.role(creator.getRole().getName()).action("CREATE_PENDING_EMPLOYEE")
						.message("Admin created pending employee").module("USER").entity("PendingEmployee")
						.entityId(pending.getEmployeeId()) // TO WHOM
						.serviceName("user-service").details("{" + "\"createdBy\":\"" + creator.getEmployeeId() + "\","
								+ "\"targetEmployeeId\":\"" + pending.getEmployeeId() + "\"" + "}")
						.build());
			} catch (Exception ex) {
				log.warn("Audit failed for pending employee creation");
			}

			/* Return response DTO (without creating actual user yet) */
			return UserResponseDTO.builder().employeeId(pending.getEmployeeId()).email(pending.getEmail())
					.firstName(pending.getFirstName()).lastName(pending.getLastName())
					.department(pending.getDepartment()).designation(pending.getDesignation()).role(pending.getRole())
					.dateOfJoining(pending.getDateOfJoining()).phoneNumber(pending.getPhoneNumber())
					.userType(pending.getUserType()).username(pending.getUsername()).address(pending.getAddress())
					.createdByName(creator.getFirstName() + " " + creator.getLastName())
					.createdByEmployeeId(creator.getEmployeeId()).createdByRole(creatorRole).build();
		}

		/** ================= SUPER_ADMIN FLOW ================= */
		/* If creator is SUPER_ADMIN → directly create and save user */
		/** SUPER_ADMIN DIRECT CREATION */
		byte[] imageBytes = null;

		try {
			imageBytes = image != null ? image.getBytes() : null;
		} catch (IOException e) {
			throw new RuntimeException("Image upload failed");
		}

		return saveUserDirectly(request, creator, imageBytes);
	}

	/** ========================= LOGIN =============POST============ */
	@Override
	public LoginResponseDTO login(LoginRequestDTO request) {
		log.info("Login attempt started for email={}", request.getEmail());
		/** 1️) Authenticate credentials (Spring Security) */
		try {
			authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(), // EMAIL as
																											// username
					request.getPassword()));
			log.info("Authentication successful for email={}", request.getEmail());

		} catch (BadCredentialsException ex) {
			log.warn("Authentication failed: Bad credentials for email={}", request.getEmail());
			throw new InvalidCredentialsException(null);
		} catch (DisabledException ex) {
			log.warn("Authentication failed: Account disabled for email={}", request.getEmail());
			throw new AccountDisabledException(request.getEmail());
		} catch (LockedException ex) {
			log.warn("Authentication failed: Account locked for email={}", request.getEmail());
			throw new AccountLockedException("Account locked: " + request.getEmail());
		}

		/** 2️) Fetch user from DB */
		User user = userRepository.findByEmail(request.getEmail()).orElseThrow(() -> {
			log.error("User not found in database: email={}", request.getEmail());
			return new UserNotFoundException("User not found");
		});
		log.info("User found: email={}, employeeId={}", user.getEmail(), user.getEmployeeId());

		/** 3️) Business rule: active user only */
		if (!user.isActive()) {
			throw new RuntimeException("Your account has been terminated. Contact Admin.");
		}

		/** 4️) Generate JWT tokens */
		String accessToken = jwtUtil.generateAccessToken(user.getEmail(), List.of(user.getRole().getName()),
				user.getDepartment(), user.getEmployeeId());
		log.info("Access token generated for email={} with employeeId={}", user.getEmail(), user.getEmployeeId());

		String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());
		log.info("Refresh token generated for email={}", user.getEmail());

		/** 5️) AUDIT LOG (NON-BLOCKING, SAFE) */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("LOGIN").user(user.getEmployeeId())
					.role(user.getRole().getName()).action("LOGIN_SUCCESS").message("User logged in successfully")
					.module("AUTH").entity("User").entityId(user.getEmployeeId()).serviceName("user-service")
					.details("{\"email\":\"" + user.getEmail() + "\"}").build());
		} catch (Exception ex) {
			/** NEVER break login because of audit */
			log.warn("Audit service unavailable. Skipping audit log. Reason={}", ex.getMessage());
		}

		/** 6️) Return response */
		LoginResponseDTO responseDTO = new LoginResponseDTO(accessToken, refreshToken, user.getEmail(),
				user.getRole().getName());
		log.info("Login successful for email={}, role={}", user.getEmail(), user.getRole().getName());

		return responseDTO;
	}

	// ========================= FIND =========================
	// ========================= PROFILE =========================
	@Transactional(readOnly = true)
	public UserResponseDTO getProfile(String email) {
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));

		log.info("User fetched successfully: {}", user.getEmail());
		log.info("User role: {}", user.getRole() != null ? user.getRole().getName() : "NULL");

		return userMapper.toResponse(user);
	}

	@Override
	@Transactional
	public UserResponseDTO updateProfile(String email, UserProfileUpdateDTO request) {
		User user = findByEmail(email);

		if (request.getFirstName() != null && !request.getFirstName().trim().isEmpty()) {
			user.setFirstName(request.getFirstName());
		}
		if (request.getLastName() != null && !request.getLastName().trim().isEmpty()) {
			user.setLastName(request.getLastName());
		}
		if (request.getPhoneNumber() != null && !request.getPhoneNumber().trim().isEmpty()) {
			user.setPhoneNumber(normalizePhone(request.getPhoneNumber()));
		}
		if (request.getProfileImage() != null && !request.getProfileImage().isEmpty()) {
			setProfileImage(user, request.getProfileImage());
		}

		user.setUpdatedAt(LocalDateTime.now());

		List<UserResponseDTO> admins = getEmployeesByRole("ADMIN");

		if (admins == null || admins.isEmpty()) {
			throw new IllegalStateException("No ADMIN found to assign ticket");
		}
		String title = "Profile Updated: " + LocalDateTime.now();

		String adminEmployeeId = admins.get(0).getEmployeeId();

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(adminEmployeeId);
		dto2.setEmployeeId(user.getEmployeeId());
		dto2.setMessage("Profile Updated: " + user.getEmployeeId());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(user.getEmployeeId()) // WHO (current
																										// logged-in
																										// user)
					.role(user.getRole().getName()).action("UPDATE_PROFILE").message("User updated profile")
					.module("USER").entity("User").entityId(user.getEmployeeId()) // TO WHOM (self)
					.serviceName("user-service").build());
		} catch (Exception ex) {
			log.warn("Audit failed for profile update");
		}

		return userMapper.toResponse(userRepository.save(user));
	}

	// ========================= REPORTING =========================

	// ========================= HELPERS =========================
	private String normalizePhone(String phone) {
		return phone == null ? null : phone.startsWith("+91") ? phone : "+91" + phone;
	}

	private void setProfileImage(User user, MultipartFile image) {
		if (image == null || image.isEmpty())
			return;
		if (image.getSize() > 2 * 1024 * 1024)
			throw InvalidProfileImageException.tooLarge();

		String type = image.getContentType();
		if (type == null || !List.of("image/jpeg", "image/png").contains(type))
			throw InvalidProfileImageException.invalidType(type);
		try {
			user.setProfileImage(image.getBytes());
		} catch (Exception e) {
			throw new ImageUploadFailedException();
		}
	}

	@Override
	public User findByEmail(String email) {
		return userRepository.findByEmail(email)
				.orElseThrow(() -> new UserNotFoundException("User not found with email: " + email));
	}

	@Override
	@Transactional
	public void changePasswordByEmployeeId(String employeeId, ChangePasswordRequestDTO request) {
		User user = findByEmployeeId(employeeId);

		/* 1️) Validate current password */
		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Current password incorrect");
		}

		/* 2️) Prevent reuse */
		if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("New password cannot be same");
		}

		/* 3️) Update */
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setUpdatedAt(LocalDateTime.now());

		userRepository.save(user);

		log.info("Password updated successfully for employeeId={}", employeeId);

		/** AUDIT: PASSWORD CHANGE */
		auditFeignClient.logAudit(
				AuditRequest.builder().level("SECURITY").user(user.getEmployeeId()).role(user.getRole().getName())
						.action("CHANGE_PASSWORD").message("User changed password").module("USER").entity("User")
						.entityId(user.getEmployeeId()).serviceName("user-service").details("{}").build());

		String title = "Employee Registration " + LocalDateTime.now();

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(user.getEmployeeId());
		dto2.setEmployeeId(user.getEmployeeId());
		dto2.setMessage("Password Changed Sucessfully: " + user.getEmployeeId());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
	}

	public User findByEmployeeId(String employeeId) {
		return userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("User not found with employeeId: " + employeeId));
	}

	@Override
	@Transactional(readOnly = true)
	public List<EmployeeDTO> findByActiveTrue() {

		String loggedInEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User loggedInUser = userRepository.findByEmail(loggedInEmail)
				.orElseThrow(() -> new RuntimeException("User not found"));

		String role = loggedInUser.getRole().getName();

		List<User> users = new ArrayList<>();

		// ================= SUPER_ADMIN =================
		if ("SUPER_ADMIN".equalsIgnoreCase(role)) {

			List<User> adminTierUsers = userRepository.findByRole_NameInAndActiveTrue(ADMIN_TIERS);

			List<User> employees = userRepository.findByRole_NameIgnoreCaseAndActiveTrue("EMPLOYEE");

			users.addAll(adminTierUsers);
			users.addAll(employees);
		}

		// ================= ADMIN =================
		else if ("ADMIN".equalsIgnoreCase(role)) {

			users = userRepository.findByRole_NameIgnoreCaseAndActiveTrue("EMPLOYEE");

		}

		else {
			throw new RuntimeException("Access denied");
		}

		List<EmployeeDTO> employeeDTOList = users.stream()
				.map(user -> new EmployeeDTO(user.getEmployeeId(), user.getDateOfJoining(), user.getDepartment(),
						user.getFirstName(), user.getLastName(), user.getRole(), user.getProfileImage()))
				.collect(Collectors.toList());

		return employeeDTOList;
	}

	@Override
	public List<String> getAllDepartments() {
		/* Returns distinct department names, sorted, no null/blank */
		return userRepository.findDistinctDepartments().stream().filter(d -> d != null && !d.trim().isEmpty())
				.map(String::trim).distinct().sorted().toList();
	}

	@Override
	public List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount() {
		return userRepository.getDepartmentWiseEmployeeCount();
	}

	@Override
	public List<UserResponseDTO> getEmployees(List<String> employeeIds, List<String> departments) {
		List<User> users;

		if (employeeIds != null && !employeeIds.isEmpty()) {
			users = userRepository.findByEmployeeIdIn(employeeIds);
		} else if (departments != null && !departments.isEmpty()) {
			users = userRepository.findByDepartmentIn(departments);
		} else {
			users = userRepository.findByActiveTrue();
		}

		return users.stream().map(this::toResponseDTO).toList();
	}

	private UserResponseDTO toResponseDTO(User user) {

		return UserResponseDTO.builder().employeeId(user.getEmployeeId()).email(user.getEmail())
				.department(user.getDepartment()).build();
	}

	/**
	 * ========= GET EMPLOYEES CREATED BY ADMIN ==========
	 */
	/**
	 * Purpose: This method returns users based on logged-in user's role.
	 * 
	 * Business Rules: - SUPER_ADMIN can view: 1) All management roles (ADMIN,
	 * PROJECT_MANAGER, HR, OPERATIONAL_MANAGER, SECURITY_ADMIN) 2) All EMPLOYEEs
	 * created by ADMIN - ADMIN can view: 1) Only EMPLOYEEs created by themselves -
	 * Other roles are denied access.
	 * 
	 * Security: - Uses SecurityContext to identify logged-in user. - Method is
	 * marked as readOnly transaction for performance optimization.
	 */
	@Override
	@Transactional(readOnly = true)
	public List<UserResponseDTO> getEmployeesCreatedByAdmin() {

		/* Get logged-in email */
		String loggedInEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		/* Fetch logged-in user */
		User loggedInUser = userRepository.findByEmail(loggedInEmail)
				.orElseThrow(() -> new UserNotFoundException("User not found"));

		String loggedInRole = loggedInUser.getRole().getName();

		List<User> resultUsers = new ArrayList<>();

		/** ================= SUPER_ADMIN ================= */
		if ("SUPER_ADMIN".equalsIgnoreCase(loggedInRole)) {
			/* 1️ Fetch all admin-tier users dynamically */
			List<User> adminTierUsers = userRepository.findByRole_NameInAndActiveTrue(ADMIN_TIERS);
			/* 2️ Fetch all EMPLOYEEs created by ANY ADMIN tier */
			List<User> employees = userRepository
					.findByRole_NameIgnoreCaseAndCreatedBy_Role_NameInAndActiveTrue("EMPLOYEE", ADMIN_TIERS);
			resultUsers.addAll(adminTierUsers);
			resultUsers.addAll(employees);
		}

		/** ================= ADMIN ================= */
		else if ("ADMIN".equalsIgnoreCase(loggedInRole)) {
			resultUsers = userRepository.findByCreatedByAndRole_NameAndActiveTrue(loggedInUser, "EMPLOYEE");
		} else {
			throw new AuthenticationServiceException("Access denied. Only ADMIN or SUPER_ADMIN allowed.");
		}

		return resultUsers.stream().map(userMapper::toResponse).toList();
	}

	/** ========================= TERMINATE EMPLOYEE ========================= */
	@Override
	@Transactional
	public void terminateUser(String employeeId, String reason, String terminatedBy) {
		/** ================= TARGET USER ================= */
		User targetUser = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Target user not found"));

		/** ================= PREVENT DOUBLE TERMINATION ================= */
		if (!targetUser.isActive()) {
			throw new RuntimeException("Employee already terminated");
		}

		/** ================= ACTOR USER ================= */
		User actor = userRepository.findByEmployeeId(terminatedBy)
				.orElseThrow(() -> new RuntimeException("Terminator not found"));
		String actorRole = actor.getRole().getName();
		String targetRole = targetUser.getRole().getName();

		/** ================= RULE 1 ================= */
		if (!"SUPER_ADMIN".equalsIgnoreCase(actorRole)) {
			throw new RuntimeException("Only SUPER_ADMIN can directly terminate users");
		}

		/** ================= RULE 2 ================= */
		if ("SUPER_ADMIN".equalsIgnoreCase(targetRole)) {
			throw new RuntimeException("SUPER_ADMIN cannot terminate another SUPER_ADMIN");
		}

		/** ================= SOFT DELETE ================= */
		targetUser.setActive(false);
		userRepository.save(targetUser);

		/** ================= STORE TERMINATION ================= */
		TerminatedEmployee terminated = new TerminatedEmployee();
		terminated.setEmployeeId(targetUser.getEmployeeId());
		terminated.setUsername(targetUser.getUsername());
		terminated.setEmail(targetUser.getEmail());
		terminated.setDepartment(targetUser.getDepartment());
		terminated.setTerminationReason(reason != null ? reason : "No reason provided");
		terminated.setTerminatedBy(actor.getEmployeeId());
		terminated.setTerminatedAt(LocalDateTime.now());

		terminatedEmployeeRepository.save(terminated);

		/** ================= AUDIT ================= */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(actor.getEmployeeId()) // WHO
																											// (SUPER_ADMIN)
					.role(actor.getRole().getName()).action("TERMINATE_USER").message("User terminated").module("USER")
					.entity("User").entityId(targetUser.getEmployeeId()) // TO WHOM
					.serviceName("user-service").details("{" + "\"terminatedBy\":\"" + actor.getEmployeeId() + "\","
							+ "\"reason\":\"" + reason + "\"" + "}")
					.build());
		} catch (Exception ex) {
			log.warn("Audit failed for termination");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(actor.getEmployeeId());

		/** 1️⃣ Notify TERMINATED USER */
		notification.setEmployeeId(targetUser.getEmployeeId());
		notification.setTitle("Employment Terminated");
		notification.setMessage(
				"Your employment has been terminated by Super Admin." + (reason != null ? " Reason: " + reason : ""));
		notificationClient.createNotificationForServices(notification);

		/** 2️⃣ Notify CREATOR ADMIN (if exists) */
		User creatorAdmin = targetUser.getCreatedBy();
		if (creatorAdmin != null && "ADMIN".equalsIgnoreCase(creatorAdmin.getRole().getName())) {
			notification.setEmployeeId(creatorAdmin.getEmployeeId());
			notification.setTitle("Employee Terminated");
			notification.setMessage("Employee " + targetUser.getEmployeeId() + " has been terminated by Super Admin.");
			notificationClient.createNotificationForServices(notification);
		}
	}

	/**
	 * ==================== GET EMPLOYEE STATUS BY EMPLOYEE ID====================
	 */

	/**
	 * Purpose: This method returns the current status of an employee.
	 * 
	 * What it provides: - Employee active/inactive status - If inactive
	 * (terminated), it also returns: • Termination date • Termination reason
	 * 
	 * Use Case: - Admin dashboard - HR monitoring - Employee status tracking
	 * 
	 * Transaction: - Marked as readOnly for performance optimization since no data
	 * modification occurs.
	 */
	@Override
	@Transactional(readOnly = true)
	public UserStatusDTO getEmployeeStatusByEmployeeId(String employeeId) {

		/** ================= FETCH USER ================= */
		/* Retrieve employee by employeeId */
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("Employee not found"));

		/** ================= CREATE RESPONSE DTO ================= */
		UserStatusDTO dto = new UserStatusDTO();
		dto.setEmployeeId(user.getEmployeeId());
		dto.setActive(user.isActive());

		/** ================= TERMINATION DETAILS (IF INACTIVE) ================= */
		/* If employee is not active, fetch termination details */
		if (!user.isActive()) {
			terminatedEmployeeRepository.findByEmployeeId(user.getEmployeeId()).ifPresent(term -> {
				dto.setTerminatedAt(term.getTerminatedAt());
				dto.setTerminationReason(term.getTerminationReason());
			});
		}

		return dto;
	}

	@Override
	@Transactional(readOnly = true)
	public List<String> getActiveEmployeeIds() {
		return userRepository.findActiveEmployeeIds();
	}

	// /** ========================= UPDATE ADMIN PROFILE IMAGE
	// ========================= */
	// Purpose:
	// This method allows an ADMIN to update their profile image.
	//
	// Business Rules:
	// - Only users with ADMIN role can update profile image.
	// - Image is stored as byte array in database.
	// - Validates user existence before updating.
	// - Throws exception if image upload fails.
	//
	// Use Case:
	// - Admin dashboard profile settings
	// - Profile management module
	@Transactional
	@Override
	public UserResponseDTO updateAdminProfileImage(String employeeId, MultipartFile image) {

		// ================= FETCH USER =================
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));

		String role = user.getRole().getName();

		// ================= ROLE VALIDATION =================
		if (!role.equals("ADMIN") && !role.equals("SUPER_ADMIN") && !role.equals("PROJECT_MANAGER")) {
			throw new RuntimeException("Only ADMIN or SUPER_ADMIN can update profile image");
		}

		// ================= IMAGE VALIDATION =================
		if (image == null || image.isEmpty()) {
			throw new RuntimeException("Image file is required");
		}

		// 5MB LIMIT
		if (image.getSize() > 5 * 1024 * 1024) {
			throw new RuntimeException("Image size must be less than 5MB");
		}

		// Optional: Validate image type
		String contentType = image.getContentType();
		if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png")
				&& !contentType.equals("image/jpg"))) {
			throw new RuntimeException("Only JPG, JPEG, PNG images are allowed");
		}

		// ================= IMAGE PROCESSING =================
		try {
			user.setProfileImage(image.getBytes());
		} catch (Exception e) {
			throw new RuntimeException("Failed to upload image");
		}

		// ================= SAVE USER =================
		userRepository.save(user);

		// ================= AUDIT LOG =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(user.getEmployeeId()).role(role)
					.action("UPDATE_PROFILE_IMAGE").message("Profile image updated successfully").module("USER")
					.entity("User").entityId(user.getEmployeeId()).serviceName("user-service").build());
		} catch (Exception ex) {
			log.warn("Audit failed for profile image update");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(user.getEmployeeId());

		/** 1️⃣ Notify USER (SELF) */
		notification.setEmployeeId(user.getEmployeeId());
		notification.setTitle("Profile Image Updated");
		notification.setMessage("Your profile image has been updated successfully.");
		notificationClient.createNotificationForServices(notification);

		return userMapper.toResponse(user);
	}
	// /** ========================= REMOVE ADMIN PROFILE IMAGE
	// ========================= */
	// Purpose:
	// This method allows an ADMIN to remove their profile image.
	//
	// Business Rules:
	// - Only users with ADMIN role can remove profile image.
	// - Profile image is cleared by setting it to null in database.
	// - Validates user existence before performing operation.
	//
	// Use Case:
	// - Admin profile settings
	// - Image reset functionality

	/**
	 * =================== REMOVE ADMIN PROFILE IMAGE ================
	 */
	/**
	 * Purpose: This method allows an ADMIN to remove their profile image.
	 * 
	 * Business Rules: - Only users with ADMIN role can remove profile image. -
	 * Profile image is cleared by setting it to null in database. - Validates user
	 * existence before performing operation.
	 * 
	 * Use Case: - Admin profile settings - Image reset functionality
	 */
	@Override
	public void removeAdminProfileImage(String employeeId) {

		/** ================= FETCH USER ================= */
		/* Retrieve user by employeeId */
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));
		/** ================= ROLE VALIDATION ================= */
		/* Ensure only ADMIN can remove profile image */
		if (!user.getRole().getName().equals("ADMIN") && !user.getRole().getName().equals("PROJECT_MANAGER")
				&& !user.getRole().getName().equals("SUPER_ADMIN")) {
			throw new RuntimeException("Only admin can remove profile image");
		}
		/** ================= REMOVE IMAGE ================= */
		/* Set profile image to null (clear stored image) */
		user.setProfileImage(null);
		/* Save updated entity */
		userRepository.save(user);
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(user.getEmployeeId())
					.role(user.getRole().getName()).action("REMOVE_PROFILE_IMAGE").message("Profile image removed")
					.module("USER").entity("User").entityId(user.getEmployeeId()).serviceName("user-service").build());
		} catch (Exception ex) {
			log.warn("Audit failed for image removal");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(user.getEmployeeId());

		/** 1️⃣ Notify ADMIN (SELF) */
		notification.setEmployeeId(user.getEmployeeId());
		notification.setTitle("Profile Image Removed");
		notification.setMessage("Your profile image has been removed successfully.");
		notificationClient.createNotificationForServices(notification);
	}

	@Override
	public List<UserResponseDTO> getEmployeesByRole(String role) {
		String normalized = normalizeRole(role);
		return userRepository.findByRole_NameIgnoreCase(normalized).stream().map(this::toUserResponse).toList();
	}

	private String normalizeRole(String role) {
		if (role == null)
			return null;
		String r = role.trim().toUpperCase();
		return r.startsWith("ROLE_") ? r.substring(5) : r;
	}

	private UserResponseDTO toUserResponse(User user) {
		return UserResponseDTO.builder().employeeId(user.getEmployeeId()).email(user.getEmail())
				.firstName(user.getFirstName()).lastName(user.getLastName()).username(user.getUsername())
				.userType(user.getUserType()).designation(user.getDesignation()).department(user.getDepartment())
				.build();
	}

	@Override
	public List<UserResponseDTO> getEmployeesByDepartment(String department) {
		List<User> users = userRepository.findByDepartmentAndActiveTrue(department);
		return users.stream().map(this::toUserResponse).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public UserResponseDTO getEmployeeByDepartment(String employeeId) {
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));
		return toUserResponse(user);
	}

	/**
	 * ========================= APPROVE PENDING EMPLOYEE =========================
	 */
	/**
	 * Purpose: This method allows a SUPER_ADMIN to approve a pending employee
	 * request.
	 * 
	 * Business Flow: 1) Only SUPER_ADMIN can approve. 2) Fetch pending employee
	 * from pending table. 3) Retrieve original ADMIN who created the request. 4)
	 * Convert PendingEmployee → UserRegisterRequestDTO. 5) Create actual User
	 * record using saveUserDirectly(). 6) Remove record from PendingEmployee table
	 * after approval.
	 * 
	 * Transaction: - Marked with @Transactional to ensure atomic operation. - If
	 * any step fails, entire process is rolled back.
	 */

	@Override
	@Transactional
	public UserResponseDTO approvePendingEmployee(String employeeId) {
		/** ================= GET LOGGED-IN APPROVER ================= */
		/* Retrieve authenticated user email from SecurityContext (JWT) */
		String approverEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		/* Fetch approver details */
		User approver = userRepository.findByEmail(approverEmail)
				.orElseThrow(() -> new UserNotFoundException("Approver not found"));

		/** ================= ROLE VALIDATION ================= */
		/* Only SUPER_ADMIN is allowed to approve pending employees */
		if (!"SUPER_ADMIN".equalsIgnoreCase(approver.getRole().getName())) {
			throw new RuntimeException("Only SUPER_ADMIN can approve");
		}

		/** ================= FETCH PENDING EMPLOYEE ================= */
		PendingEmployee pending = pendingEmployeeRepository.findByEmployeeId(employeeId);
		if (pending == null)
			throw new RuntimeException("Pending employee not found");

		/** ================= GET ORIGINAL ADMIN ================= */
		/* Identify the ADMIN who originally created this request */
		User originalAdmin = userRepository.findByEmail(pending.getCreatedByEmail())
				.orElseThrow(() -> new RuntimeException("Original creator not found"));

		/** ================= MAP PENDING → REQUEST DTO ================= */
		/* Convert PendingEmployee data into UserRegisterRequestDTO */
		UserRegisterRequestDTO request = new UserRegisterRequestDTO();
		request.setEmail(pending.getEmail());
		request.setFirstName(pending.getFirstName());
		request.setLastName(pending.getLastName());
		request.setPassword(pending.getPassword());
		request.setRole(pending.getRole());
		request.setDateOfJoining(pending.getDateOfJoining());
		request.setDateOfBirth(pending.getDateOfBirth());
		request.setEmployeeId(pending.getEmployeeId());
		request.setPhoneNumber(pending.getPhoneNumber());
		request.setDepartment(pending.getDepartment());
		request.setUserType(pending.getUserType());
		request.setDesignation(pending.getDesignation());
		request.setUsername(pending.getUsername());
		request.setAddress(pending.getAddress());
		/** IMAGE COPIED FROM PENDING */
		byte[] image = pending.getProfileImage();

		/** ================= CREATE ACTUAL USER ================= */
		/* Pass original ADMIN as creator */
		UserResponseDTO savedUser = saveUserDirectly(request, originalAdmin, image);
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("APPROVE").user(approver.getEmployeeId()) // WHO
					.role(approver.getRole().getName()).action("APPROVE_PENDING_EMPLOYEE")
					.message("Pending employee approved").module("USER").entity("PendingEmployee").entityId(employeeId) // TO
																														// WHOM
					.serviceName("user-service").build());
		} catch (Exception ex) {
			log.warn("Audit failed for approval");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(approver.getEmployeeId());

		// 1️⃣ Notify ORIGINAL ADMIN
		notification.setEmployeeId(originalAdmin.getEmployeeId());
		notification.setTitle("Pending Employee Approved");
		notification.setMessage("Employee " + employeeId + " has been approved by Super Admin.");
		notificationClient.createNotificationForServices(notification);

		/** ================= CLEANUP ================= */
		/* Remove record from pending table after successful approval */
		pendingEmployeeRepository.delete(pending);
		return savedUser;
	}

	/**
	 * This method is used by SUPER_ADMIN to create users directly without going
	 * through pending approval workflow.
	 */

	/**
	 * Purpose: - Creates a new user immediately in the system. - Handles role
	 * creation if role does not exist. - Supports profile image upload. - Triggers
	 * audit logging. - Sends notification after successful creation.
	 * 
	 * Security Context: - This method is typically called only after SUPER_ADMIN
	 * validation.
	 * 
	 * Note: - Includes role auto-creation logic if role is missing in database.
	 */
	private UserResponseDTO saveUserDirectly(UserRegisterRequestDTO request, User creator, byte[] image) {

		/** ================= ROLE FETCH / CREATE ================= */
		/* Try to fetch role from database */
		/* If not found, create and save new role dynamically */
		Role role = roleRepository.findByName(request.getRole().toUpperCase()).orElseGet(() -> {
			Role r = new Role();
			r.setName(request.getRole().toUpperCase());
			return roleRepository.save(r);
		});

		/** ================= CREATE USER ENTITY ================= */
		User user = new User();
		user.setEmail(request.getEmail());
		user.setFirstName(request.getFirstName());
		user.setLastName(request.getLastName());
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		user.setRole(role);
		user.setEmployeeId(request.getEmployeeId());
		user.setPhoneNumber(request.getPhoneNumber());
		user.setDepartment(request.getDepartment());
		user.setDateOfJoining(request.getDateOfJoining());
		user.setDateOfBirth(request.getDateOfBirth());
		user.setUserType(request.getUserType());
		user.setActive(true);
		user.setDesignation(request.getDesignation());
		user.setCreatedBy(creator);
		user.setUsername(request.getUsername() != null ? request.getUsername()
				: request.getFirstName() + " " + request.getLastName());
		user.setAddress(request.getAddress());
		user.setCreatedAt(LocalDateTime.now());
		user.setUpdatedAt(LocalDateTime.now());

		/** ================= PROFILE IMAGE HANDLING ================= */
		/** IMAGE STORED HERE */
		if (image != null) {
			user.setProfileImage(image);
		}

		/* Save user to database */
		User savedUser = userRepository.save(user);

		/** ================= AUDIT LOGGING ================= */
		/* Record user creation event for tracking and compliance */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(creator.getEmployeeId()) // WHO
					.role(creator.getRole().getName()).action("CREATE_USER").message("User created").module("USER")
					.entity("User").entityId(savedUser.getEmployeeId()) // TO WHOM
					.serviceName("user-service").details("{" + "\"createdBy\":\"" + creator.getEmployeeId() + "\","
							+ "\"role\":\"" + savedUser.getRole().getName() + "\"" + "}")
					.build());
		} catch (Exception ex) {
			log.warn("Audit failed for user creation");
		}

		/** ================= NOTIFICATION ================= */
		/* Notify ADMIN after successful user creation */
		List<UserResponseDTO> admins = getEmployeesByRole("ADMIN");
		if (admins == null || admins.isEmpty())
			throw new RuntimeException("No ADMIN found to assign ticket");

		String title = "Employee Registration " + LocalDateTime.now();
		String adminEmployeeId = admins.get(0).getEmployeeId();

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(adminEmployeeId);
		dto2.setEmployeeId(savedUser.getEmployeeId());
		dto2.setMessage("Registration Successful: " + savedUser.getEmployeeId());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);

		return userMapper.toResponse(savedUser);
	}

	/** This method promotes an EMPLOYEE to an Administrative Tier role. */

	/**
	 * Purpose: - Allows role upgrade from EMPLOYEE to an approved ADMIN tier role.
	 * - Ensures only EMPLOYEE users can be promoted. - Validates that the new role
	 * is part of allowed ADMIN_TIERS list. - Updates user's role in database.
	 * 
	 * Business Rules: 1) Target user must currently have EMPLOYEE role. 2) New role
	 * must exist in ADMIN_TIERS. 3) Role must exist in Role table. 4) After
	 * validation, role is updated and saved.
	 */

	@Transactional
	public void promoteEmployeeToAdminTier(String employeeId, String newRoleName) {
		/** ================= GET ACTOR FROM SECURITY CONTEXT ================= */
		String actorEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User actor = userRepository.findByEmail(actorEmail).orElseThrow(() -> new RuntimeException("Actor not found"));

		/* Only SUPER_ADMIN can promote */
		if (!"SUPER_ADMIN".equalsIgnoreCase(actor.getRole().getName())) {
			throw new RuntimeException("Only SUPER_ADMIN can promote users");
		}

		/** ================= FETCH TARGET USER ================= */
		User targetUser = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));

		/** ================= VALIDATE CURRENT ROLE ================= */
		if (!"EMPLOYEE".equalsIgnoreCase(targetUser.getRole().getName())) {
			throw new RuntimeException("Only EMPLOYEE can be promoted.");
		}

		/** ================= VALIDATE NEW ROLE ================= */
		if (!ADMIN_TIERS.contains(newRoleName)) {
			throw new RuntimeException("Invalid Administrative Tier role.");
		}

		/** ================= FETCH ROLE ENTITY ================= */
		Role newRole = roleRepository.findByName(newRoleName).orElseThrow(() -> new RuntimeException("Role not found"));

		/** ================= UPDATE ROLE ================= */
		targetUser.setRole(newRole);
		userRepository.save(targetUser);

		/** ================= AUDIT LOG ================= */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(actor.getEmployeeId()) // WHO
					.role(actor.getRole().getName()).action("PROMOTE_USER").message("User promoted to " + newRoleName)
					.module("USER").entity("User").entityId(targetUser.getEmployeeId()) // TO WHOM
					.serviceName("user-service").details("{" + "\"promotedBy\":\"" + actor.getEmployeeId() + "\","
							+ "\"oldRole\":\"EMPLOYEE\"," + "\"newRole\":\"" + newRoleName + "\"" + "}")
					.build());
		} catch (Exception ex) {
			log.warn("Audit failed for promotion");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(actor.getEmployeeId());

		/** 1️⃣ Notify PROMOTED USER */
		notification.setEmployeeId(targetUser.getEmployeeId());
		notification.setTitle("Role Updated");
		notification.setMessage("You have been promoted to " + newRoleName + " by Super Admin.");
		notificationClient.createNotificationForServices(notification);

		/** 2️⃣ Notify CREATOR ADMIN (if exists) */
		User creatorAdmin = targetUser.getCreatedBy();
		if (creatorAdmin != null && "ADMIN".equalsIgnoreCase(creatorAdmin.getRole().getName())) {
			notification.setEmployeeId(creatorAdmin.getEmployeeId());
			notification.setTitle("Employee Promoted");
			notification.setMessage(
					"Employee " + targetUser.getEmployeeId() + " has been promoted to " + newRoleName + ".");
			notificationClient.createNotificationForServices(notification);
		}
	}

	/**
	 * ========================= UPDATE SUPER ADMIN DETAILS=========================
	 */
	/**
	 * Purpose: This method allows a SUPER_ADMIN to update details of ADMIN or
	 * EMPLOYEE users.
	 * 
	 * Business Rules: 1) Only SUPER_ADMIN can perform this operation. 2) Target
	 * user must be either ADMIN or EMPLOYEE. 3) Supports partial updates (null-safe
	 * field updates). 4) Supports optional profile image update. 5) Stores old
	 * values for audit tracking. 6) Records audit log without blocking main
	 * transaction.
	 * 
	 * Transaction: - Uses @Transactional to ensure data consistency during update.
	 */
	@Override
	@Transactional
	public UserResponseDTO updateSuperAdminDetails(String employeeId, SuperAdminUpdateProfileDTO request) {

		/** ================= 1️⃣ GET LOGGED-IN USER ================= */
		String userEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User loggedInUser = userRepository.findByEmail(userEmail)
				.orElseThrow(() -> new RuntimeException("Logged-in user not found"));

		String loggedInRole = loggedInUser.getRole().getName();

		/** ================= 2️⃣ FETCH TARGET USER ================= */
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Target user not found"));

		String targetRole = user.getRole().getName();

		/** ================= 3️⃣ ROLE-BASED AUTHORIZATION ================= */
		/**
		 * RULES: SUPER_ADMIN → ADMIN, EMPLOYEE, PROJECT_MANAGER ADMIN → ONLY EMPLOYEE
		 */
		if ("SUPER_ADMIN".equalsIgnoreCase(loggedInRole)) {

			if (!List.of("ADMIN", "EMPLOYEE", "PROJECT_MANAGER").contains(targetRole)) {
				throw new RuntimeException("SUPER_ADMIN can update only ADMIN, EMPLOYEE, or PROJECT_MANAGER");
			}

		} else if ("ADMIN".equalsIgnoreCase(loggedInRole)) {

			if (!"EMPLOYEE".equalsIgnoreCase(targetRole)) {
				throw new RuntimeException("ADMIN can update only EMPLOYEE profiles");
			}

		} else {
			throw new RuntimeException("Access Denied: Unauthorized role");
		}

		/** ================= 4️⃣ STORE OLD VALUES (AUDIT PURPOSE) ================= */
		String oldData = String.format("FirstName: %s, LastName: %s, Dept: %s, Designation: %s", user.getFirstName(),
				user.getLastName(), user.getDepartment(), user.getDesignation());

		/** ================= 5️⃣ PATCH UPDATE (NULL-SAFE) ================= */
		if (request.getFirstName() != null)
			user.setFirstName(request.getFirstName());

		if (request.getLastName() != null)
			user.setLastName(request.getLastName());

		if (request.getEmployeeId() != null)
			user.setEmployeeId(request.getEmployeeId());

		if (request.getPhoneNumber() != null)
			user.setPhoneNumber(request.getPhoneNumber());

		if (request.getDepartment() != null)
			user.setDepartment(request.getDepartment());

		if (request.getDesignation() != null)
			user.setDesignation(request.getDesignation());

		if (request.getUserType() != null)
			user.setUserType(request.getUserType());

		if (request.getAddress() != null)
			user.setAddress(request.getAddress());
		
		if(request.getUsername() != null)
			user.setUsername(request.getUsername());
		
		if(request.getDateOfJoining() != null)
			user.setDateOfJoining(request.getDateOfJoining());
		
		if(request.getDateOfBirth() != null)
			user.setDateOfBirth(request.getDateOfBirth());
		
		if(request.getRole() != null)
			user.setRole(request.getRole());

		/** ================= 6️⃣ PROFILE IMAGE UPDATE ================= */
		if (request.getProfileImage() != null && !request.getProfileImage().isEmpty()) {
			try {
				user.setProfileImage(request.getProfileImage().getBytes());
			} catch (Exception e) {
				throw new RuntimeException("Image update failed");
			}
		}

		/** ================= 7️⃣ UPDATE TIMESTAMP ================= */
		user.setUpdatedAt(LocalDateTime.now());

		/** ================= 8️⃣ SAVE USER ================= */
		User saved = userRepository.save(user);

		/** ================= 9️⃣ AUDIT LOGGING ================= */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(loggedInUser.getEmployeeId())
					.role(loggedInUser.getRole().getName()).action("USER_UPDATE")
					.message("User updated by " + loggedInRole).module("USER").entity("User")
					.entityId(saved.getEmployeeId()).serviceName("user-service")
					.details("{\"oldData\":\"" + oldData + "\"}").build());
		} catch (Exception ex) {
			// Do NOT block main flow if audit fails
		}

		/** ================= 🔔 10️⃣ NOTIFICATIONS ================= */

		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(loggedInUser.getEmployeeId());

		/** 1️⃣ Notify UPDATED USER */
		notification.setEmployeeId(saved.getEmployeeId());
		notification.setTitle("Profile Updated");
		notification.setMessage("Your profile has been updated by " + loggedInRole + ".");
		notificationClient.createNotificationForServices(notification);

		/** 2️⃣ Notify CREATOR ADMIN (if exists) */
		User creatorAdmin = saved.getCreatedBy();
		if (creatorAdmin != null && "ADMIN".equalsIgnoreCase(creatorAdmin.getRole().getName())) {

			notification.setEmployeeId(creatorAdmin.getEmployeeId());
			notification.setTitle("User Profile Updated");
			notification
					.setMessage("Profile of " + saved.getEmployeeId() + " has been updated by " + loggedInRole + ".");

			notificationClient.createNotificationForServices(notification);
		}

		/** ================= 11️⃣ RETURN RESPONSE ================= */
		return userMapper.toResponse(saved);
	}

	/**
	 * This method retrieves all pending employee requests. Purpose: - Used by
	 * SUPER_ADMIN to view pending approvals. - Returns list ordered by creation
	 * date (oldest first). - Maps entity to DTO for response safety.
	 */
	@Override
	public List<PendingEmployeeDTO> getAllPendingEmployees() {

		return pendingEmployeeRepository.findByStatusOrderByCreatedAtAsc("PENDING").stream().map(p -> {

			PendingEmployeeDTO dto = new PendingEmployeeDTO();

			dto.setEmployeeId(p.getEmployeeId());
			dto.setFirstName(p.getFirstName());
			dto.setLastName(p.getLastName());
			dto.setEmail(p.getEmail());
			dto.setRole(p.getRole());
			dto.setDepartment(p.getDepartment());
			dto.setCreatedByEmail(p.getCreatedByEmail());
			dto.setUserType(p.getUserType());
			dto.setCreatedAt(p.getCreatedAt());

			/* FETCH CREATOR NAME FROM USER TABLE */
			userRepository.findByEmail(p.getCreatedByEmail()).ifPresent(creator -> {
				dto.setCreatedByName(creator.getFirstName() + " " + creator.getLastName());
			});

			return dto;
		}).toList();
	}

	@Override
	@Transactional
	public void rejectPendingEmployee(String employeeId, String reason) {

		/* Get logged-in user */
		String approverEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User approver = userRepository.findByEmail(approverEmail)
				.orElseThrow(() -> new RuntimeException("Approver not found"));

		// ================= ROLE VALIDATION =================
		if (!"SUPER_ADMIN".equalsIgnoreCase(approver.getRole().getName())) {
			throw new RuntimeException("Only SUPER_ADMIN can reject pending employees");
		}

		// ================= FETCH PENDING EMPLOYEE =================
		PendingEmployee pending = pendingEmployeeRepository.findByEmployeeId(employeeId);

		if (pending == null) {
			throw new RuntimeException("Pending employee not found");
		}

		// ================= PREVENT DOUBLE ACTION =================
		if (!"PENDING".equalsIgnoreCase(pending.getStatus())) {
			throw new RuntimeException("Employee request already processed");
		}

		// ================= UPDATE STATUS ONLY =================
		pending.setStatus("REJECTED");

		// (Optional) You can store rejection reason if needed
		// pending.setRejectionReason(reason);

		pendingEmployeeRepository.save(pending);

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("REJECT").user(approver.getEmployeeId())
					.role(approver.getRole().getName()).action("REJECT_PENDING_EMPLOYEE")
					.message("Pending employee rejected").module("USER").entity("PendingEmployee").entityId(employeeId)
					.serviceName("user-service").details("{\"reason\":\"" + reason + "\"}").build());
		} catch (Exception ex) {
			log.warn("Audit failed for rejection");
		}

		/** ================= NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(approver.getEmployeeId());

		/** 1️⃣ Notify ORIGINAL ADMIN */
		User originalAdmin = userRepository.findByEmail(pending.getCreatedByEmail())
				.orElseThrow(() -> new RuntimeException("Original creator not found"));

		notification.setEmployeeId(originalAdmin.getEmployeeId());
		notification.setTitle("Pending Employee Rejected");
		notification.setMessage("Employee " + employeeId + " has been rejected by Super Admin. Reason: " + reason);
		notificationClient.createNotificationForServices(notification);

	}

	/**
	 * To get all the project managers to display to assign projects by super admin
	 * by chandrabose
	 */
	@Override
	@Transactional(readOnly = true)
	public List<ProjectManagerResponseDTO> getAllProjectManagers() {

		// ================= GET LOGGED-IN USER =================
		String email = SecurityContextHolder.getContext().getAuthentication().getName();

		User actor = userRepository.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

		// ================= FETCH PROJECT MANAGERS =================
		List<User> pmUsers = userRepository.findActiveUsersByRoleName("PROJECT_MANAGER");

		// ================= AUDIT LOG =================
		try {
			auditFeignClient.logAudit(
					AuditRequest.builder().level("READ").user(actor.getEmployeeId()).role(actor.getRole().getName())
							.action("VIEW_PROJECT_MANAGERS").message("Fetched all active project managers")
							.module("USER").entity("User").entityId("PROJECT_MANAGER_LIST").serviceName("user-service")
							.details("{\"count\":\"" + pmUsers.size() + "\"}").build());
		} catch (Exception ex) {
			log.warn("Audit failed while fetching project managers");
		}

		// ================= RESPONSE =================
		return pmUsers.stream()
				.map(user -> ProjectManagerResponseDTO.builder().id(user.getId()).employeeId(user.getEmployeeId())
						.firstName(user.getFirstName()).lastName(user.getLastName()).email(user.getEmail())
						.department(user.getDepartment()).designation(user.getDesignation()).build())
				.toList();
	}

	@Override
	@Transactional
	public UserResponseDTO updateSuperAdminProfile(String employeeId, SuperAdminUpdateRequestDTO request) {

		// 1️⃣ Find user
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("User not found with email: " + employeeId));

		String role = user.getRole().getName();

		// 2️⃣ Check role
		if (!"SUPER_ADMIN".equalsIgnoreCase(role)) {
			throw new AuthenticationServiceException("Only SUPER_ADMIN can update this profile");
		}

		// 3️⃣ Update allowed fields only

		if (request.getFirstName() != null && !request.getFirstName().trim().isEmpty()) {
			user.setFirstName(request.getFirstName());
		}

		if (request.getLastName() != null && !request.getLastName().trim().isEmpty()) {
			user.setLastName(request.getLastName());
		}

		if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
			user.setEmail(request.getEmail());
		}

		if (request.getPhoneNumber() != null && !request.getPhoneNumber().trim().isEmpty()) {
			user.setPhoneNumber(normalizePhone(request.getPhoneNumber()));
		}

		if (request.getDepartment() != null && !request.getDepartment().trim().isEmpty()) {
			user.setDepartment(request.getDepartment());
		}

		if (request.getAddress() != null && !request.getAddress().trim().isEmpty()) {
			user.setAddress(request.getAddress());
		}

		user.setUpdatedAt(LocalDateTime.now());

		User savedUser = userRepository.save(user);

		/** AUDIT LOG */
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(savedUser.getEmployeeId())
					.role(savedUser.getRole().getName()).action("UPDATE_SUPER_ADMIN_PROFILE")
					.message("Super Admin updated profile").module("USER").entity("User")
					.entityId(savedUser.getEmployeeId()).serviceName("user-service").build());
		} catch (Exception ex) {
			log.warn("Audit failed for SUPER_ADMIN profile update");
		}

		/** ================= 6️⃣ NOTIFICATIONS (NEW) ================= */
		NotificationDto notification = new NotificationDto();
		notification.setCreatedBy(savedUser.getEmployeeId());

		/** 1️⃣ Notify SELF */
		notification.setEmployeeId(savedUser.getEmployeeId());
		notification.setTitle("Profile Updated");
		notification.setMessage("Your Super Admin profile has been updated successfully.");
		notificationClient.createNotificationForServices(notification);

		return userMapper.toResponse(savedUser);
	}

	@Override
	@Transactional(readOnly = true)
	public List<EmployeeDTO> findAll() {

		String loggedInEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User loggedInUser = userRepository.findByEmail(loggedInEmail)
				.orElseThrow(() -> new RuntimeException("User not found"));

		String role = loggedInUser.getRole().getName();

		List<User> users = new ArrayList<>();

		// ================= SUPER_ADMIN =================
		if ("SUPER_ADMIN".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role)) {

			List<User> adminTierUsers = userRepository.findByRole_NameInAndActiveTrue(ADMIN_TIERS);

			List<User> employees = userRepository.findByRole_NameIgnoreCaseAndActiveTrue("EMPLOYEE");

			users.addAll(adminTierUsers);
			users.addAll(employees);
		}

		else {
			throw new RuntimeException("Access denied");
		}

		List<EmployeeDTO> employeeDTOList = users.stream()
				.map(user -> new EmployeeDTO(user.getEmployeeId(), user.getDateOfJoining(), user.getDepartment(),
						user.getFirstName(), user.getLastName(), user.getRole(), user.getProfileImage()))
				.collect(Collectors.toList());

		return employeeDTOList;
	}

	@Override
	public List<EmployeeDTO> findByActiveTrueAdmins() {
		// TODO Auto-generated method stub
		List<User> adminTierUsers = userRepository.findByRole_NameInAndActiveTrue(ADMIN_TIERS);

		return adminTierUsers.stream()
				.map(user -> new EmployeeDTO(user.getEmployeeId(), user.getDateOfJoining(), user.getDepartment(),
						user.getFirstName(), user.getLastName(), user.getRole(), user.getProfileImage()))
				.collect(Collectors.toList());
	}

}