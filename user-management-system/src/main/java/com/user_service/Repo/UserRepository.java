package com.user_service.Repo;

import com.user_service.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
	boolean existsByEmail(String email);

	boolean existsByEmployeeId(String employeeId);

	Optional<User> findByEmail(String email);

	Optional<User> findByEmployeeId(String employeeId);
	
	List<User> findByEmployeeIdIn(List<String> employeeIds);
	List<User> findByDepartmentIn(List<String> departments);
}