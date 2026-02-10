
package com.thrikaal.repo;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thrikaal.entity.LeaveRequest;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
	// Method to find leave requests by employeeId
	List<LeaveRequest> findByEmployeeId(String employeeId);

	// Custom method to find leave requests by employeeId and status
	List<LeaveRequest> findByEmployeeIdAndStatusIgnoreCase(String employeeId, String status);
	
	
	
	@Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END FROM LeaveRequest l " +
	           "WHERE l.employeeId = :employeeId AND " +
	           "((:startDate BETWEEN l.startDate AND l.endDate) OR " +
	           "(:endDate BETWEEN l.startDate AND l.endDate) OR " +
	           "(l.startDate BETWEEN :startDate AND :endDate))")
	    boolean existsByEmployeeIdAndDateOverlap(
	            @Param("employeeId") String employeeId,
	            @Param("startDate") LocalDate startDate,
	            @Param("endDate") LocalDate endDate);

	List<LeaveRequest> findByStatus(String pending);
}
