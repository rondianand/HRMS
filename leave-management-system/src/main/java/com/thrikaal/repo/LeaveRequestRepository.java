package com.thrikaal.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.LeaveRequest;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
	// Method to find leave requests by employeeId
	List<LeaveRequest> findByEmployeeId(String employeeId);

	// Custom method to find leave requests by employeeId and status
	List<LeaveRequest> findByEmployeeIdAndStatusIgnoreCase(String employeeId, String status);

	List<LeaveRequest> findByStatus(String pending);

}