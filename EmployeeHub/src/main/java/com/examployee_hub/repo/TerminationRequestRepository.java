package com.examployee_hub.repo;


import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.examployee_hub.entity.TerminationRequest;

public interface TerminationRequestRepository
        extends JpaRepository<TerminationRequest, Long> {
	
	boolean existsByEmployeeIdAndStatus(String employeeId, TerminationRequest.Status status);

	boolean existsByEmployeeIdAndStatusIn(String employeeId, List<TerminationRequest.Status> statuses);
	List<TerminationRequest> findByStatus(TerminationRequest.Status status);
	 
}