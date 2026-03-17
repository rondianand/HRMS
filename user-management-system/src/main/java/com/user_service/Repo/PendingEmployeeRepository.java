package com.user_service.Repo;
 
import com.user_service.Entity.PendingEmployee;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
 
public interface PendingEmployeeRepository extends JpaRepository<PendingEmployee, Long> {

    List<PendingEmployee> findAllByOrderByCreatedAtAsc();

    PendingEmployee findByEmployeeId(String employeeId);

    boolean existsByEmail(String email);

    boolean existsByEmployeeId(String employeeId);
    List<PendingEmployee> findByStatusOrderByCreatedAtAsc(String status);

}
 