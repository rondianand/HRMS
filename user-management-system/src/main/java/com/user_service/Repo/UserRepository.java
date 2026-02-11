package com.user_service.Repo;
import java.util.List;

import com.user_service.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
	boolean existsByEmail(String email);

	boolean existsByEmployeeId(String employeeId);

	Optional<User> findByEmail(String email);

	Optional<User> findByEmployeeId(String employeeId);
	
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
}