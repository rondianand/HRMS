package com.user_service.Controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.user_service.DTO.*;
import com.user_service.Entity.User;
import com.user_service.Service.UserService;
import com.user_service.config.JwtUtil;
import com.user_service.feignclient.NotificationClient;

import org.springframework.http.MediaType;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {
	private final UserService userService;
	private final JwtUtil jwtUtil;
	private final NotificationClient notificationClient;

	@PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<UserResponseDTO> register(@RequestPart(value = "data", required = true) String data,
			@RequestPart(value = "image", required = false) MultipartFile image) throws Exception {

		ObjectMapper mapper = new ObjectMapper();
		mapper.findAndRegisterModules();
		UserRegisterRequestDTO request = mapper.readValue(data, UserRegisterRequestDTO.class);
		return ResponseEntity.status(201).body(userService.register(request, image));

	}

	@PostMapping("/login")
	public ResponseEntity<LoginResponseDTO> login(@RequestBody LoginRequestDTO request, HttpServletResponse response) {
		LoginResponseDTO login = userService.login(request);
		ResponseCookie accessCookie = ResponseCookie.from("ACCESS_TOKEN", login.getAccessToken()).httpOnly(true)
				.secure(false).path("/").sameSite("Lax").maxAge(15 * 60).build();
		ResponseCookie refreshCookie = ResponseCookie.from("REFRESH_TOKEN", login.getRefreshToken()).httpOnly(true)
				.secure(false).path("/").sameSite("Lax").maxAge(7 * 24 * 60 * 60).build();
		response.addHeader("Set-Cookie", accessCookie.toString());
		response.addHeader("Set-Cookie", refreshCookie.toString());
		return ResponseEntity.ok(login);
	}

	/** ---------------- REFRESH ---------------- */
	@PostMapping("/refresh")
	public ResponseEntity<?> refresh(@CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken,
			HttpServletResponse response) {
		if (refreshToken == null) {
			return ResponseEntity.status(401).body(Map.of("error", "Missing refresh token"));
		}
		String email = jwtUtil.extractEmail(refreshToken);
		User user = userService.findByEmail(email);
		String newAccess = jwtUtil.generateAccessToken(user.getEmail(), List.of(user.getRole().getName()),
				user.getEmployeeId(), user.getDepartment());
		Cookie access = new Cookie("ACCESS_TOKEN", newAccess);
		access.setHttpOnly(true);
		access.setPath("/");
		access.setMaxAge(15 * 60);
		access.setSecure(false);
		response.addCookie(access);
		return ResponseEntity.ok(Map.of("message", "Access token refreshed"));
	}

	/** ---------------- CURRENT USER ---------------- */
	@GetMapping("/me")
	public ResponseEntity<UserResponseDTO> getCurrentUser() {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		log.info("Authentication object: {}", auth);
		if (auth == null || !auth.isAuthenticated()) {
			return ResponseEntity.status(401).body(null);
		}
		String email = auth.getName();
		return ResponseEntity.ok(userService.getProfile(email));
	}

	@PutMapping(value = "/update", consumes = "multipart/form-data")
	public ResponseEntity<UserResponseDTO> update(@ModelAttribute UserProfileUpdateDTO request) {
		String employeeId = SecurityContextHolder.getContext().getAuthentication().getName();
		return ResponseEntity.ok(userService.updateProfile(employeeId, request));
	}

	@PostMapping("/change-password")
	public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequestDTO request) {
		String employeeId = getEmployeeId();
		userService.changePasswordByEmployeeId(employeeId, request);
		return ResponseEntity.ok("Password updated successfully");
	}

	private String getEmployeeId() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null || !auth.isAuthenticated()) {
			throw new RuntimeException("Unauthorized");
		}
		return (String) auth.getDetails();
	}

	/** LOGOUT ENDPOINT */
	@PostMapping("/logout")
	public ResponseEntity<?> logout(HttpServletResponse response) {
		String employeeId = SecurityContextHolder.getContext().getAuthentication().getName();
		log.info("Logging out user");
		Cookie access = new Cookie("ACCESS_TOKEN", null);
		access.setHttpOnly(true);
		access.setPath("/");
		access.setMaxAge(0);
		Cookie refresh = new Cookie("REFRESH_TOKEN", null);
		refresh.setHttpOnly(true);
		refresh.setPath("/");
		refresh.setMaxAge(0);
		response.addCookie(access);
		response.addCookie(refresh);
		
		String title = "CheckedOut: ";

		NotificationDto dto2 = new NotificationDto();
		dto2.setCreatedBy(employeeId);
		dto2.setEmployeeId(employeeId);
		dto2.setMessage("CheckedOut Sucessfully at: " + LocalDateTime.now());
		dto2.setTitle(title);

		notificationClient.createNotificationForServices(dto2);
		return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
	}

	/** to fetch the employees created by the admin */
	@GetMapping("/admin/employees")
	public ResponseEntity<List<UserResponseDTO>> getMyEmployees() {
		return ResponseEntity.ok(userService.getEmployeesCreatedByAdmin());
	}

	/** SOURCE OF TRUTH API (FOR OTHER SERVICES) */
	@GetMapping("/admin/active-employee-ids")
	public List<String> getActiveEmployeeIds() {
		return userService.getActiveEmployeeIds();
	}

//	@PutMapping("/admin/terminate/{employeeId}")
//	public ResponseEntity<String> terminateEmployee(@PathVariable String employeeId,
//			@RequestParam(required = false) String reason) {
//		userService.terminateEmployee(employeeId, reason);
//		return ResponseEntity.ok("Employee terminated successfully");
//	}

	@GetMapping("/admin/{employeeId}")
	public ResponseEntity<UserStatusDTO> getEmployeeStatus(@PathVariable String employeeId) {
		UserStatusDTO status = userService.getEmployeeStatusByEmployeeId(employeeId);
		return ResponseEntity.ok(status);
	}

	@GetMapping("/employees")
	public List<EmployeeDTO> findAll() {
		List<EmployeeDTO> allEmps = userService.findByActiveTrue();
		return allEmps;
	}

	@GetMapping("/departments")
	public ResponseEntity<List<String>> getAllDepartments() {
		return ResponseEntity.ok(userService.getAllDepartments());
	}

	/** UPDATE ADMIN PROFILE IMAGE */
	@PutMapping(value = "/admin/profile-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<UserResponseDTO> updateAdminProfileImage(@RequestPart("image") MultipartFile image) {

		String employeeId = getEmployeeId();
		UserResponseDTO response = userService.updateAdminProfileImage(employeeId, image);
		return ResponseEntity.ok(response);
	}

	/** REMOVE ADMIN PROFILE IMAGE */
	@DeleteMapping("/admin/profile-image")
	public ResponseEntity<?> removeAdminProfileImage() {
		String employeeId = getEmployeeId();
		userService.removeAdminProfileImage(employeeId);
		return ResponseEntity.ok(Map.of("message", "Profile image removed successfully"));
	}

	@GetMapping("/by-role")
	public List<UserResponseDTO> getEmployeesByRole(@RequestParam String role) {
		return userService.getEmployeesByRole(role);
	 }
	 //ANAND
	 @GetMapping("/super_admin/pending")
	 public ResponseEntity<List<PendingEmployeeDTO>> getPendingEmployees(Authentication authentication) {

	     String email = authentication.getName();
	     User currentUser = userService.findByEmail(email);

	     if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole().getName())) {
	         return ResponseEntity.status(403).build();
	     }

	     return ResponseEntity.ok(userService.getAllPendingEmployees());
	 }
	 
	 //ANAND
	 @PostMapping("/super_admin/approve/{employeeId}")
	 public ResponseEntity<UserResponseDTO> approvePendingEmployee(@PathVariable String employeeId) {
	     String email = SecurityContextHolder
	             .getContext()
	             .getAuthentication()
	             .getName();
	     User approver = userService.findByEmail(email);
	     String approverEmployeeId = getEmployeeId();

	     if (!"SUPER_ADMIN".equalsIgnoreCase(approver.getRole().getName())) {
	         return ResponseEntity.status(403).build();
	     }

	     UserResponseDTO approvedUser = userService.approvePendingEmployee(employeeId,approverEmployeeId);
	     return ResponseEntity.ok(approvedUser);

	 }
	 //Anand
	 @PostMapping("/super_admin/reject/{employeeId}")
	 public ResponseEntity<String> rejectPendingEmployee(
	         @PathVariable String employeeId,
	         @RequestParam(required = false) String reason) {

	     String email = SecurityContextHolder
	             .getContext()
	             .getAuthentication()
	             .getName();
	     
	     String createdBy = getEmployeeId();

	     User approver = userService.findByEmail(email);

	     // Security check
	     if (!"SUPER_ADMIN".equalsIgnoreCase(approver.getRole().getName())) {
	         return ResponseEntity.status(403)
	                 .body("Only SUPER_ADMIN can reject.");
	     }

	     userService.rejectPendingEmployee(employeeId, reason,createdBy);

	     return ResponseEntity.ok("Pending employee rejected successfully");
	 }
	 
	 //ANAND
	 @PostMapping("/super_admin/promote/{employeeId}")
	 public ResponseEntity<?> promoteEmployee(
	         @PathVariable String employeeId,
	         @RequestParam String roleName) {

	     // 🔹 Get logged-in user email (your existing pattern)
	     String email = SecurityContextHolder
	             .getContext()
	             .getAuthentication()
	             .getName();

	     String createdBy = getEmployeeId();
	     
	     User currentUser = userService.findByEmail(email);

	     // 🔐 Only SUPER_ADMIN allowed
	     if (!"SUPER_ADMIN".equalsIgnoreCase(currentUser.getRole().getName())) {
	         return ResponseEntity.status(403)
	                 .body("Only SUPER_ADMIN can elevate tier status.");
	     }

	     // 🔥 Call service
	     userService.promoteEmployeeToAdminTier(employeeId, roleName,createdBy);

	     return ResponseEntity.ok("Employee promoted successfully");
	 }
	 //ANAND
	 /** SuperAdmin UPDATing the details of employee or admin  */
	 @PutMapping(value = "/super_admin/update/{employeeId}",
		        consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
		public ResponseEntity<UserResponseDTO> updateSuperAdminDetails(
		        @PathVariable String employeeId,
		        @ModelAttribute SuperAdminUpdateProfileDTO request) {
		 
		 String createdBy = getEmployeeId();
		    return ResponseEntity.ok(
		            userService.updateSuperAdminDetails(employeeId, request,createdBy)
		    );
		}
	 //ANAND
	 @PutMapping("/admin/terminate/{employeeId}")
	 public ResponseEntity<String> terminateUser(
	         @PathVariable String employeeId,
	         @RequestParam(required = false) String reason) {

	     Authentication auth = SecurityContextHolder.getContext().getAuthentication();
	     String email = auth.getName();

	     User currentUser = userService.findByEmail(email);

	     userService.terminateUser(
	             employeeId,
	             reason,
	             currentUser.getEmployeeId()
	     );

	     return ResponseEntity.ok("User terminated successfully");
	 }
	

	     
	 
	@GetMapping("/by-department")
	public ResponseEntity<List<UserResponseDTO>> getEmployeesByDepartment(@RequestParam String department) {

		return ResponseEntity.ok(userService.getEmployeesByDepartment(department));
	}

	@GetMapping("/by-employee")
	public ResponseEntity<UserResponseDTO> getEmployeeByEmployeeId(@RequestParam String employeeId) {

		return ResponseEntity.ok(userService.getEmployeeByDepartment(employeeId));
	}

	/**
	 * To get all the project managers to display to assign projects by super admin
	 * by chandrabose
	 */
	@GetMapping("/project-managers")
	public ResponseEntity<List<ProjectManagerResponseDTO>> getAllProjectManagers() {

		return ResponseEntity.ok(userService.getAllProjectManagers());
	}
}