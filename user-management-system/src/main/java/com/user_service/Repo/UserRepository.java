package com.user_service.Repo;



import java.util.List;

import com.user_service.DTO.DepartmentEmployeeCountDTO;
import com.user_service.Entity.Role;
import com.user_service.Entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // ================= BASIC VALIDATION QUERIES =================

    boolean existsByEmail(String email);
    // Checks whether email already exists

    boolean existsByEmployeeId(String employeeId);
    // Checks whether employeeId already exists

    Optional<User> findByEmail(String email);
    // Finds user by email

    Optional<User> findByEmployeeId(String employeeId);
    // Finds user by employeeId

    // ================= ROLE + CREATOR BASED QUERIES =================

    List<User> findByCreatedByAndRole_NameAndActiveTrue(User createdBy, String role);
    // Finds active users created by specific user and having specific role

    // ================= ACTIVE USER QUERIES =================

    @Query("select u.employeeId from User u where u.active = true")
    List<String> findActiveEmployeeIds();
    // Returns all active employeeIds

    List<User> findByActiveTrue();
    // Returns all active users

    List<User> findByEmployeeIdIn(List<String> employeeIds);
    // Finds users by list of employeeIds

    List<User> findByDepartmentIn(List<String> departments);
    // Finds users belonging to multiple departments

    Optional<User> findByEmployeeIdAndActiveTrue(String employeeId);
    // Finds active user by employeeId

    // ================= DEPARTMENT QUERIES =================

    @Query("select distinct u.department from User u where u.department is not null")
    List<String> findDistinctDepartments();
    // Returns all unique departments

    @Query("""
            SELECT new com.user_service.DTO.DepartmentEmployeeCountDTO(
                u.department,
                COUNT(u)
            )
            FROM User u
            WHERE u.active = true
            GROUP BY u.department
        """)
    List<DepartmentEmployeeCountDTO> getDepartmentWiseEmployeeCount();
    // Returns employee count grouped by department

    List<User> findByDepartmentAndActiveTrue(String department);
    // Finds active users by department

    // ================= ROLE-BASED QUERIES =================

    List<User> findByRole_NameIgnoreCase(String normalized);
    // Finds users by role name (case-insensitive)

    // SUPER_ADMIN → Get all active ADMINs
    List<User> findByRole_NameIgnoreCaseAndActiveTrue(String roleName);

    // SUPER_ADMIN → Get EMPLOYEES created by any ADMIN
    List<User> findByRole_NameIgnoreCaseAndCreatedBy_Role_NameIgnoreCaseAndActiveTrue(
            String employeeRole,
            String creatorRole);

    // ================= DYNAMIC ROLE-BASED METHODS =================

    List<User> findByRoleAndActiveTrue(Role role);
    // Finds active users by Role entity

    List<User> findByRoleAndCreatedBy_RoleAndActiveTrue(
            Role role,
            Role creatorRole
    );
    // Finds users by role and creator role

    List<User> findByCreatedByAndRoleAndActiveTrue(
            User createdBy,
            Role role
    );
    // Finds users created by specific user with specific role

    List<User> findByRole_NameInAndActiveTrue(List<String> managementRoles);
    // Finds active users whose role name is in given list
	Optional<User> findByRole_NameIgnoreCase(String normalized);

	List<User> findByDepartmentAndActiveTrue(String department);

	/**
	 * To get all the project managers to display to assign projects by super admin
	 * by chandrabose
	 */
	@Query("""
			SELECT u FROM User u
			JOIN u.role r
			WHERE r.name = :roleName
			AND u.active = true
			""")
	List<User> findActiveUsersByRoleName(String roleName);
}