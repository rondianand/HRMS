package com.user_service.Service;



import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import com.user_service.DTO.*;
import com.user_service.Entity.User;

public interface UserService {

    // ================= AUTHENTICATION =================

    UserResponseDTO register(UserRegisterRequestDTO request, MultipartFile image);
    // Registers a new user with role-based logic and optional profile image

    LoginResponseDTO login(LoginRequestDTO request);
    // Authenticates user and returns login response (e.g., JWT)

    // ================= PASSWORD MANAGEMENT =================

    void changePasswordByEmployeeId(String employeeId, ChangePasswordRequestDTO request);
    // Changes password for user identified by employeeId

    // ================= PROFILE MANAGEMENT =================

    UserResponseDTO getProfile(String employeeId);
    // Retrieves profile information of a user

    UserResponseDTO updateProfile(String employeeId, UserProfileUpdateDTO request);
    // Updates user profile details

    UserResponseDTO updateAdminProfileImage(String employeeId, MultipartFile image);
    // Updates profile image for ADMIN  anand

    UserResponseDTO updateSuperAdminDetails(String employeeId, SuperAdminUpdateProfileDTO request);
    // Allows SUPER_ADMIN to update ADMIN/EMPLOYEE details anand

    void removeAdminProfileImage(String employeeId);
    // Removes profile image for ADMIN

    // ================= USER LOOKUP =================

    User findByEmail(String email);
    // Finds User entity by email

    List<UserResponseDTO> getEmployeesCreatedByAdmin();
    // Returns employees based on role-based access rules

    List<UserResponseDTO> getEmployees(List<String> employeeIds, List<String> departments);
    // Retrieves employees filtered by employeeIds and departments

    List<UserResponseDTO> getEmployeesByRole(String role);
    // Retrieves users by role  

    List<UserResponseDTO> getEmployeesByDepartment(String department);
    // Retrieves users by department

    UserResponseDTO getEmployeeByDepartment(String employeeId);
    // Retrieves specific employee using department-based logic

    // ================= STATUS & TERMINATION =================

    UserStatusDTO getEmployeeStatusByEmployeeId(String employeeId);
    // Returns active/inactive status and termination details

    List<String> getActiveEmployeeIds();
    // Returns list of active employee IDs

//    void terminateEmployee(String employeeId, String reason);
//    // Soft deletes (deactivates) employee and stores termination record

    void terminateUser(String employeeId, String reason, String terminatedBy);
    List<EmployeeDTO> findByActiveTrue();
    // Returns all active employees

    // ================= ORGANIZATION REPORTING =================

    List<String> getAllDepartments();
    // Returns all departments in the system

    List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount();
    // Returns employee count grouped by department

    // ================= APPROVAL WORKFLOW =================

    UserResponseDTO approvePendingEmployee(String employeeId);
    // SUPER_ADMIN approves pending employee and creates actual user anand
 
  void rejectPendingEmployee(String employeeId, String reason);
    
    List<PendingEmployeeDTO> getAllPendingEmployees();
    // Retrieves all pending employee requests anand

    // ================= ROLE MANAGEMENT =================

    void promoteEmployeeToAdminTier(String employeeId, String newRoleName);
    // Promotes EMPLOYEE to allowed administrative tier role anand
}
	UserResponseDTO getEmployeeByDepartment(String employeeId);

	/**
	 * To get all the project managers to display to assign projects by super admin
	 * by chandrabose
	 */
	List<ProjectManagerResponseDTO> getAllProjectManagers();
}
