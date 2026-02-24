package com.user_service.Service;

import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.user_service.DTO.*;
import com.user_service.Entity.User;

public interface UserService {

	UserResponseDTO register(UserRegisterRequestDTO request, MultipartFile image);

	LoginResponseDTO login(LoginRequestDTO request);

	void changePasswordByEmployeeId(String employeeId, ChangePasswordRequestDTO request);

	UserResponseDTO getProfile(String employeeId);

	UserResponseDTO updateProfile(String employeeId, UserProfileUpdateDTO request);

	User findByEmail(String email);

	List<UserResponseDTO> getEmployeesCreatedByAdmin();

	UserStatusDTO getEmployeeStatusByEmployeeId(String employeeId);

	List<String> getActiveEmployeeIds();

	void terminateEmployee(String employeeId, String reason);

	List<EmployeeDTO> findByActiveTrue();

	List<UserResponseDTO> getEmployees(List<String> employeeIds, List<String> departments);

	List<String> getAllDepartments();

	List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount();

	UserResponseDTO updateAdminProfileImage(String employeeId, MultipartFile image);

	void removeAdminProfileImage(String employeeId);

	List<UserResponseDTO> getEmployeesByRole(String role);

	List<UserResponseDTO> getEmployeesByDepartment(String department);

	UserResponseDTO getEmployeeByDepartment(String employeeId);

	/**
	 * To get all the project managers to display to assign projects by super admin
	 * by chandrabose
	 */
	List<ProjectManagerResponseDTO> getAllProjectManagers();
}
