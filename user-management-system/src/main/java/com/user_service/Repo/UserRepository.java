package com.user_service.Repo;

import java.util.List;

import com.user_service.DTO.DepartmentEmployeeCountDTO;
import com.user_service.Entity.User;
<<<<<<< HEAD
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
=======
>>>>>>> main

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

	boolean existsByEmail(String email);

	boolean existsByEmployeeId(String employeeId);

	Optional<User> findByEmail(String email);

	Optional<User> findByEmployeeId(String employeeId);
<<<<<<< HEAD
	
	// 🔑 ADMIN DASHBOARD (ONLY ACTIVE)
	List<User> findByCreatedByAndRole_NameAndActiveTrue(
	        User createdBy,
	        String role
	);


    // 🔑 USED BY OTHER SERVICES
//    List<User> findByEmployeeIdInAndActiveTrue(List<String> employeeIds);
//
//    List<User> findByDepartmentInAndActiveTrue(List<String> departments);

    // 🔑 GLOBAL ACTIVE EMPLOYEES
    @Query("select u.employeeId from User u where u.active = true")
    List<String> findActiveEmployeeIds();
	
	

	
	List<User> findByEmployeeIdIn(List<String> employeeIds);
	List<User> findByDepartmentIn(List<String> departments);
// origin/vijay
=======

	List<User> findByCreatedByAndRole_NameAndActiveTrue(User createdBy, String role);

	@Query("select u.employeeId from User u where u.active = true")
	List<String> findActiveEmployeeIds();
	List<User> findByActiveTrue(); 	
	List<User> findByEmployeeIdIn(List<String> employeeIds);
	List<User> findByDepartmentIn(List<String> departments);
	Optional<User> findByEmployeeIdAndActiveTrue(String employeeId);
	
	@Query("select distinct u.department from User u where u.department is not null")
    List<String> findDistinctDepartments();
	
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
	Optional<User> findByRole_NameIgnoreCase(String normalized);
	List<User> findByDepartmentAndActiveTrue(String department);
>>>>>>> main
}