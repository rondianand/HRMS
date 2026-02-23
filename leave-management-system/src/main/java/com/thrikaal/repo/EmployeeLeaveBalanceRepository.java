<<<<<<< HEAD

=======
>>>>>>> main
package com.thrikaal.repo;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.thrikaal.entity.EmployeeLeaveBalance;

/**
 * Repository interface for managing EmployeeLeaveBalance entities.
 *
 * Provides CRUD operations and custom query methods for accessing employee
 * leave balance data.
 */
public interface EmployeeLeaveBalanceRepository extends JpaRepository<EmployeeLeaveBalance, Long> {
<<<<<<< HEAD
    Optional<EmployeeLeaveBalance> findByEmployeeId(String employeeId);

}

=======

	/**
	 * Retrieves the leave balance record for a specific employee.
	 *
	 * @param employeeId unique identifier of the employee
	 * @return Optional containing EmployeeLeaveBalance if found, otherwise empty
	 */
	Optional<EmployeeLeaveBalance> findByEmployeeId(String employeeId);
}
>>>>>>> main
