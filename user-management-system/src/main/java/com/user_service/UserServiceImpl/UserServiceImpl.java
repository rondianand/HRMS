package com.user_service.UserServiceImpl;

import com.user_service.DTO.*;
import com.user_service.Entity.Role;
import com.user_service.Entity.User;
import com.user_service.Mapp.UserMap;
import com.user_service.Repo.RoleRepository;
import com.user_service.Repo.UserRepository;
import com.user_service.Service.UserService;
import com.user_service.config.JwtUtil;
import com.user_service.exception.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.authentication.AuthenticationManager;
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

	// ========================= REGISTER =========================
	@Override
	@Transactional
	public UserResponseDTO register(UserRegisterRequestDTO request, MultipartFile image) {

		// 🔐 Authenticated creator EMAIL from JWT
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
		user.setDesignation(request.getDesignation());
		user.setDateOfJoining(request.getDateOfJoining());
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

		return userMapper.toResponse(savedUser);
	}

	// ========================= LOGIN =========================
	@Override
	public LoginResponseDTO login(LoginRequestDTO request) {

		log.info("Login attempt started for email={}", request.getEmail());

		try {
			log.debug("Authenticating user with AuthenticationManager...");
			authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(request.getEmail(), // ✅ EMAIL
																											// LOGIN
					request.getPassword()));
			log.info("Authentication successful for email={}", request.getEmail());
		} catch (org.springframework.security.authentication.BadCredentialsException ex) {
			log.warn("Authentication failed: Bad credentials for email={}", request.getEmail());
			throw new InvalidCredentialsException(null);
		} catch (org.springframework.security.authentication.DisabledException ex) {
			log.warn("Authentication failed: Account disabled for email={}", request.getEmail());
			throw new AccountDisabledException(request.getEmail());
		} catch (org.springframework.security.authentication.LockedException ex) {
			log.warn("Authentication failed: Account locked for email={}", request.getEmail());
			throw new AccountLockedException("Account locked: " + request.getEmail());
		}

		log.debug("Fetching user details from database for email={}", request.getEmail());
		User user = userRepository.findByEmail(request.getEmail()).orElseThrow(() -> {
			log.error("User not found in database: email={}", request.getEmail());
			return new UserNotFoundException("User not found");
		});
		log.info("User found: email={}, employeeId={}", user.getEmail(), user.getEmployeeId());

		// Generate tokens
		log.debug("Generating access token...");
		// Generate tokens with employeeId included
		log.debug("Generating access token with employeeId...");
		String accessToken = jwtUtil.generateAccessToken(user.getEmail(), List.of(user.getRole().getName()),
				user.getDepartment(), // ✅ department first
				user.getEmployeeId() // ✅ employeeId last
		);

		log.info("Access token generated for email={} with employeeId={}", user.getEmail(), user.getEmployeeId());

		log.debug("Generating refresh token...");
		String refreshToken = jwtUtil.generateRefreshToken(user.getEmail());
		log.info("Refresh token generated for email={}", user.getEmail());

		LoginResponseDTO responseDTO = new LoginResponseDTO(accessToken, refreshToken, user.getEmail(),
				user.getRole().getName());

		log.info("Login successful for email={}, role={}", user.getEmail(), user.getRole().getName());
		log.debug("LoginResponseDTO: {}", responseDTO);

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

		// 1️⃣ Validate current password
		if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("Current password incorrect");
		}

		// 2️⃣ Prevent reuse
		if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
			throw new InvalidCredentialsException("New password cannot be same");
		}

		// 3️⃣ Update
		user.setPassword(passwordEncoder.encode(request.getNewPassword()));
		user.setUpdatedAt(LocalDateTime.now());

		userRepository.save(user);

		log.info("Password updated successfully for employeeId={}", employeeId);
	}

	private User findByEmployeeId(String employeeId) {
		return userRepository.findByEmployeeId(employeeId)
				.orElseThrow(() -> new UserNotFoundException("User not found with employeeId: " + employeeId));
	}
	
	
	/**
	 * This is the method to get all the users
	 */	
	public List<EmployeeDTO> findAll(){
	List<User> allEmployees =	userRepository.findAll();
	
	List<EmployeeDTO> employeeDTOList = allEmployees.stream()
            .map(user -> new EmployeeDTO(
                    user.getEmployeeId(),
                    user.getDateOfJoining(),
                    user.getDepartment()
            ))
            .collect(Collectors.toList());
	
	return employeeDTOList;
	
	}
	
	 @Override
	    public List<UserResponseDTO> getEmployees(
	            List<String> employeeIds,
	            List<String> departments
	    ) {

	        List<User> users;

	        if (employeeIds != null && !employeeIds.isEmpty()) {
	            users = userRepository.findByEmployeeIdIn(employeeIds);
	        } 
	        else if (departments != null && !departments.isEmpty()) {
	            users = userRepository.findByDepartmentIn(departments);
	        } 
	        else {
	            users = userRepository.findAll();
	        }

	        return users.stream()
	                .map(this::toResponseDTO)
	                .toList();
	    }
	 
	 
	 @Override
	 public List<String> getAllDepartments() {
	     // Returns distinct department names, sorted, no null/blank
	     return userRepository.findDistinctDepartments()
	             .stream()
	             .filter(d -> d != null && !d.trim().isEmpty())
	             .map(String::trim)
	             .distinct()
	             .sorted()
	             .toList();
	 }
	 
	 private UserResponseDTO toResponseDTO(User user) {

	        return UserResponseDTO.builder()
	                .employeeId(user.getEmployeeId())
	                .email(user.getEmail())
	                .department(user.getDepartment())
	                .build();
	    }
	
	 
	 @Override
	    public List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount() {
	        return userRepository.getDepartmentWiseEmployeeCount();
	    }
	 
	 
//	 @Override
//	    public Boolean existsByEmployeeId(String employeeId) {
//	        log.info("Checking existence of employeeId: {}", employeeId);
//	        return userRepository.existsByEmployeeId(employeeId);
//	    }

}
