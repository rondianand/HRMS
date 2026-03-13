package com.thrikaal.repo;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.TaskAssignment;
import com.thrikaal.enums.TaskStatus;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, Long> {

	List<TaskAssignment> findByEmployeeId(String employeeId);

	List<TaskAssignment> findByEmployeeIdAndStatus(
	        String employeeId, TaskStatus status);

	List<TaskAssignment> findByTask_TaskId(Long taskId);

	Optional<TaskAssignment> findByTask_TaskIdAndEmployeeId(Long taskId, String employeeId);

	@Query("""
	        SELECT ta.status, COUNT(ta)
	        FROM TaskAssignment ta
	        WHERE ta.employeeId = :employeeId
	          AND ta.assignedAt BETWEEN :start AND :end
	        GROUP BY ta.status
	    """)
	    List<Object[]> countTasksByStatusAndEmployeeId(
	            String employeeId,
	            OffsetDateTime start,
	            OffsetDateTime end
	    );
}
