package com.user_service.Repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.user_service.Entity.TerminatedEmployee;


public interface TerminatedEmployeeRepository extends JpaRepository<TerminatedEmployee, Long> {
    Optional<TerminatedEmployee> findByEmployeeId(String employeeId);
}

