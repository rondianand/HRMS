
package com.thrikaal.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.EmployeeLeaveBalance;

public interface EmployeeLeaveBalanceRepository extends JpaRepository<EmployeeLeaveBalance, Long> {
    Optional<EmployeeLeaveBalance> findByEmployeeId(String employeeId);

}

