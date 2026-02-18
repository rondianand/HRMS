package com.user_service.UserServiceImpl;


import com.user_service.DTO.*;

import com.user_service.Entity.Role;

import com.user_service.Entity.TerminatedEmployee;

import com.user_service.Entity.User;

import com.user_service.Mapp.UserMap;

import com.user_service.Repo.RoleRepository;

import com.user_service.Repo.TerminatedEmployeeRepository;

import com.user_service.Repo.UserRepository;

import com.user_service.Service.UserService;

import com.user_service.config.JwtUtil;

import com.user_service.exception.*;

import com.user_service.feignclient.AuditFeignClient;
import com.user_service.feignclient.NotificationClient;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.AuthenticationManager;

import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.security.authentication.DisabledException;

import org.springframework.security.authentication.LockedException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

import java.util.List;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;

	private final RoleRepository roleRepository;

	private final UserMap userMapper;

	private final PasswordEncoder passwordEncoder;

	private final AuthenticationManager authenticationManager;

	private final JwtUtil jwtUtil;

	private final AuditFeignClient auditFeignClient;

	private final TerminatedEmployeeRepository terminatedEmployeeRepository;
	
	private final NotificationClient notificationClient;

	// ========================= REGISTER =========================
	@Override
	@Transactional
	public UserResponseDTO register(UserRegisterRequestDTO request, MultipartFile image) {

		// Authenticated creator EMAIL from JWT
		String creatorEmail = SecurityContextHolder.getContext().getAuthentication().getName();
		log.info("Authenticated creator email: {}", creatorEmail);

		User creator = userRepository.findByEmail(creatorEmail)
				.orElseThrow(() -> new UserNotFoundException("Creator not found with email: " + creatorEmail));

		String creatorRole = creator.getRole().getName();
		String targetRole = request.getRole().toUpperCase();

		log.info("CreatorRole={}, TargetRole={}", creatorRole, targetRole);

		// 🔐 Role-based creation rules
		if ("ADMIN".equalsIgnoreCase(creatorRole)) {
			if (!List.of("HR", "EMPLOYEE", "MANAGER").contains(targetRole)) {
				throw new AuthenticationServiceException("ADMIN can create only HR or MANAGER");
			}
		} else {
			throw new AuthenticationServiceException("Permission denied");
		}

		// 🔁 Uniqueness checks
		if (userRepository.existsByEmail(request.getEmail())) {
			throw new EmailAlreadyExistsException(request.getEmail());
		}

		if (userRepository.existsByEmployeeId(request.getEmployeeId())) {
			throw new EmployeeIdAlreadyExistsException(request.getEmployeeId());
		}

		// 🔐 Role fetch or create
		Role role = roleRepository.findByName(targetRole).orElseGet(() -> {
			Role r = new Role();
			r.setName(targetRole);
			return roleRepository.save(r);
		});

		// 👤 Create user
		User user = new User();
		user.setEmail(request.getEmail());
		user.setFirstName(request.getFirstName());
		user.setLastName(request.getLastName());
		user.setPassword(passwordEncoder.encode(request.getPassword()));
		user.setRole(role);
		user.setEmployeeId(request.getEmployeeId());
		user.setPhoneNumber(request.getPhoneNumber());
		user.setDepartment(request.getDepartment());
		user.setUserType(request.getUserType());
		user.setActive(true);
		user.setDesignation(request.getDesignation());
		user.setDateOfJoining(request.getDateOfJoining());
		user.setDateOfBirth(request.getDateOfBirth());
		user.setCreatedBy(creator);
		user.setUsername(request.getUsername() != null ? request.getUsername()
				: request.getFirstName() + " " + request.getLastName());
		// ✅ Save profile image
		if (image != null && !image.isEmpty()) {
			try {
				if (image.getSize() > 2 * 1024 * 1024) {
					throw new RuntimeException("Image size must be less than 2MB");
				}
				user.setProfileImage(image.getBytes());
			} catch (Exception e) {
				throw new RuntimeException("Image upload failed");
			}
		}

		if ("HR".equalsIgnoreCase(creatorRole)) {
			user.setHr(creator);
		}

		user.setCreatedAt(LocalDateTime.now());
		user.setUpdatedAt(LocalDateTime.now());
		user.setAddress(request.getAddress());
		User savedUser = userRepository.save(user);
		log.info("User created: {} with role {}", savedUser.getEmail(), savedUser.getRole().getName());

		// 🧾 AUDIT: USER CREATED
		auditFeignClient.logAudit(
				AuditRequest.builder().level("CREATE").user(creator.getEmployeeId()).role(creator.getRole().getName())
						.action("CREATE_USER").message("User created with employeeId " + savedUser.getEmployeeId())
						.module("USER").entity("User").entityId(savedUser.getEmployeeId()).serviceName("user-service")
						.details("{\"role\":\"" + savedUser.getRole().getName() + "\"}").build());
		
		
		List<UserResponseDTO> admins=getEmployeesByRole("ADMIN");
		
		if (admins == null || admins.isEmpty()) {
		    throw new IllegalStateException("No ADMIN found to assign ticket");
		}
		
		String title="Employee Registration "+LocalDateTime.now();
		
		String adminEmployeeId = admins.get(0).getEmployeeId();

		NotificationDto dto2=new NotificationDto();
		dto2.setCreatedBy(adminEmployeeId);
		dto2.setEmployeeId(request.getEmployeeId());
		dto2.setMessage("Registraion Sucessfull: "+request.getEmployeeId());
		dto2.setTitle(title);
		
		notificationClient.createNotificationForServices(dto2);

		
		return userMapper.toResponse(savedUser);
		
	}

	// ========================= LOGIN =========================
	@Override
	public LoginResponseDTO login(LoginRequestDTO request) {
		log.info("Login attempt started for email={}", request.getEmail());
		// 1️) Authenticate credentials (Spring Security)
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

		// 2️) Fetch user from DB
		User user = userRepository.findByEmail(request.getEmail()).orElseThrow(() -> {
			log.error("User not found in database: email={}", request.getEmail());
			return new UserNotFoundException("User not found");
		});
		log.info("User found: email={}, employeeId={}", user.getEmail(), user.getEmployeeId());

		// 3️) Business rule: active user only
		if (!user.isActive()) {
			throw new RuntimeException("Your account has been terminated. Contact Admin.");
		}

		// 4️) Generate JWT tokens
		String accessToken = jwtUtil.generateAccessToken(user.getEmail(), List.of(user.getRole().getName()),
				user.getDepartment(), user.getEmployeeId());
		log.info("Access token generated for email={} with employeeId={}",

				user.getEmail(), user.getEmployeeId());
		String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());
		log.info("Refresh token generated for email={}", user.getEmail());

		// 5️) 🔍 AUDIT LOG (NON-BLOCKING, SAFE)
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("LOGIN").user(user.getEmployeeId())
					.role(user.getRole().getName()).action("LOGIN_SUCCESS").message("User logged in successfully")
					.module("AUTH").entity("User").entityId(user.getEmployeeId()).serviceName("user-service")
					.details("{\"email\":\"" + user.getEmail() + "\"}").build());
		} catch (Exception ex) {
			// 🚨 NEVER break login because of audit
			log.warn("Audit service unavailable. Skipping audit log. Reason={}", ex.getMessage());
		}

		// 6️) Return response
		LoginResponseDTO responseDTO = new LoginResponseDTO(accessToken, refreshToken, user.getEmail(),
				user.getRole().getName());

		log.info("Login successful for email={}, role={}", user.getEmail(), user.getRole().getName());
		
//		
//		String title="Login Sucessfull "+LocalDateTime.now();
//		
//		NotificationDto dto2=new NotificationDto();
//		dto2.setCreatedBy(user.getEmployeeId());
//		dto2.setEmployeeId(user.getEmployeeId());
//		dto2.setMessage("Login Sucessfull: "+user.getEmployeeId());
//		dto2.setTitle(title);
//		
//		notificationClient.createNotificationForServices(dto2);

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
		
		List<UserResponseDTO> admins=getEmployeesByRole("ADMIN");
		
		if (admins == null || admins.isEmpty()) {
		    throw new IllegalStateException("No ADMIN found to assign ticket");
		}
		
		String title="Profile Updated: "+LocalDateTime.now();
		
		String adminEmployeeId = admins.get(0).getEmployeeId();

		NotificationDto dto2=new NotificationDto();
		dto2.setCreatedBy(adminEmployeeId);
		dto2.setEmployeeId(user.getEmployeeId());
		dto2.setMessage("Profile Updated: "+user.getEmployeeId());
		dto2.setTitle(title);
		
		notificationClient.createNotificationForServices(dto2);
		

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
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	@Transactional
	public void changePasswordByEmployeeId(String employeeId, ChangePasswordRequestDTO request) {

		User user = findByEmployeeId(employeeId);

		// 1️) Validate current password
		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Current password incorrect");
		}

		// 2️) Prevent reuse
		if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("New password cannot be same");
		}

		// 3️) Update
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setUpdatedAt(LocalDateTime.now());

		userRepository.save(user);

		log.info("Password updated successfully for employeeId={}", employeeId);

		// 🧾 AUDIT: PASSWORD CHANGE
		auditFeignClient.logAudit(
				AuditRequest.builder().level("SECURITY").user(user.getEmployeeId()).role(user.getRole().getName())
						.action("CHANGE_PASSWORD").message("User changed password").module("USER").entity("User")
						.entityId(user.getEmployeeId()).serviceName("user-service").details("{}").build());
		

		String title="Employee Registration "+LocalDateTime.now();
		
		

		NotificationDto dto2=new NotificationDto();
		dto2.setCreatedBy(user.getEmployeeId());
		dto2.setEmployeeId(user.getEmployeeId());
		dto2.setMessage("Password Changed Sucessfully: "+user.getEmployeeId());
		dto2.setTitle(title);
		
		notificationClient.createNotificationForServices(dto2);
	}

	public User findByEmployeeId(String employeeId) {
		return userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("User not found with employeeId: " + employeeId));
	}

	/**
	 * This is the method to get all the users
	 */
	public List<EmployeeDTO> findByActiveTrue() {
		List<User> allEmployees = userRepository.findByActiveTrue();

		List<EmployeeDTO> employeeDTOList = allEmployees
				.stream().map(user -> new EmployeeDTO(user.getEmployeeId(), user.getDateOfJoining(),
						user.getDepartment(), user.getFirstName(), user.getLastName(), user.getProfileImage()))
				.collect(Collectors.toList());

		return employeeDTOList;
	}

	@Override
	public List<String> getAllDepartments() {
		// Returns distinct department names, sorted, no null/blank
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

	@Override
	@Transactional(readOnly = true)
	public List<UserResponseDTO> getEmployeesCreatedByAdmin() {

		// 🔐 Logged-in user email from JWT
		String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();

		User admin = userRepository.findByEmail(adminEmail)
				.orElseThrow(() -> new UserNotFoundException("Admin not found"));

		// 🚫 HARD STOP if not ADMIN
		if (!"ADMIN".equalsIgnoreCase(admin.getRole().getName())) {
			throw new AuthenticationServiceException("Only ADMIN can access employees");
		}

		// 🎯 CORE LOGIC (THIS IS THE POINT)
		List<User> employees = userRepository.findByCreatedByAndRole_NameAndActiveTrue(admin, "EMPLOYEE");

		return employees.stream().map(userMapper::toResponse).toList();
	}

	@Override
	@Transactional
	public void terminateEmployee(String employeeId, String reason) {
		// 1️) Get logged-in admin
		String adminEmail = SecurityContextHolder.getContext().getAuthentication().getName();
		User admin = userRepository.findByEmail(adminEmail).orElseThrow(() -> new RuntimeException("Admin not found"));

		if (!"ADMIN".equalsIgnoreCase(admin.getRole().getName())) {
			throw new RuntimeException("Only ADMIN can terminate employees");
		}

		// 2️) Get employee
		User employee = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("Employee not found"));

		// 3️) Check that employee was created by this admin
		if (!employee.getCreatedBy().getId().equals(admin.getId())) {
			throw new RuntimeException("You can only terminate employees created by you");
		}

		// 4️) Prevent terminating other admins
		if ("ADMIN".equalsIgnoreCase(employee.getRole().getName())) {
			throw new RuntimeException("Cannot terminate another admin");
		}

		// 5️) Mark inactive
		employee.setActive(false);
		userRepository.save(employee);

		// 6️) Save to terminated table
		TerminatedEmployee terminated = new TerminatedEmployee();
		terminated.setEmployeeId(employee.getEmployeeId());
		terminated.setUsername(employee.getUsername());
		terminated.setEmail(employee.getEmail());
		terminated.setDepartment(employee.getDepartment());
		terminated.setTerminatedBy(admin.getEmployeeId());
		terminated.setTerminationReason(reason);
		terminated.setTerminatedAt(LocalDateTime.now());

		terminatedEmployeeRepository.save(terminated);

		auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(admin.getEmployeeId()) // ✅ admin
																										// performing
																										// termination
				.role(admin.getRole().getName()).action("TERMINATE_EMPLOYEE")
				.message("Employee terminated with employeeId " + employee.getEmployeeId()).module("USER")
				.entity("User").entityId(employee.getEmployeeId()) // ✅ entityId is terminated employee
				.serviceName("user-service").details("{\"reason\":\"" + reason + "\"}").build());
		

//		String title="Employee Termination "+LocalDateTime.now();
//		
//		
//		NotificationDto dto2=new NotificationDto();
//		dto2.setCreatedBy(admin.getEmployeeId());
//		dto2.setEmployeeId(admin.getEmployeeId());
//		dto2.setMessage("You have been TERMINATED: "+admin.getEmployeeId()+" For:  "+reason);
//		dto2.setTitle(title);
//		
//		notificationClient.createNotificationForServices(dto2);

	}

	@Override
	@Transactional(readOnly = true)
	public UserStatusDTO getEmployeeStatusByEmployeeId(String employeeId) {
		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("Employee not found"));

		UserStatusDTO dto = new UserStatusDTO();
		dto.setEmployeeId(user.getEmployeeId());
		dto.setActive(user.isActive());

		// If employee is inactive, fetch termination info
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

	@Override
	public UserResponseDTO updateAdminProfileImage(String employeeId, MultipartFile image) {

		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));

		if (!user.getRole().getName().equals("ADMIN")) {
			throw new RuntimeException("Only admin can update profile image");
		}

		try {
			user.setProfileImage(image.getBytes()); // if byte[]
			// OR
			// user.setImageUrl(savedPath);

		} catch (Exception e) {
			throw new RuntimeException("Failed to upload image");
		}

		userRepository.save(user);

		return userMapper.toResponse(user);
	}

	@Override
	public void removeAdminProfileImage(String employeeId) {

		User user = userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new RuntimeException("User not found"));

		if (!user.getRole().getName().equals("ADMIN")) {
			throw new RuntimeException("Only admin can remove profile image");
		}

		user.setProfileImage(null);
		userRepository.save(user);
	}
	
	@Override
    public List<UserResponseDTO> getEmployeesByRole(String role) {
        String normalized = normalizeRole(role);

        return userRepository.findByRole_NameIgnoreCase(normalized).stream()
                .map(this::toUserResponse)
                .toList();
    }

    private String normalizeRole(String role) {
        if (role == null) return null;
        String r = role.trim().toUpperCase();
        // handle "ROLE_ADMIN" and "ADMIN"
        return r.startsWith("ROLE_") ? r.substring(5) : r;
    }

    private UserResponseDTO toUserResponse(User user) {
        return UserResponseDTO.builder()
                .employeeId(user.getEmployeeId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .username(user.getUsername())
                .userType(user.getUserType())
                .designation(user.getDesignation())
                .department(user.getDepartment())
                .build();
    }
    
    @Override
    public List<UserResponseDTO> getEmployeesByDepartment(String department) {

        List<User> users = userRepository
                .findByDepartmentAndActiveTrue(department);

        return users.stream()
                .map(this::toUserResponse)
                .toList();
    }

}