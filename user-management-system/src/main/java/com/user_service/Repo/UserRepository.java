package com.user_service.Repo;

import com.user_service.DTO.DepartmentEmployeeCountDTO;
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
}