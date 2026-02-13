package com.thrikaal.repo;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.TaskReview;
import com.thrikaal.entity.Team;
 
public interface TaskReviewRepository extends JpaRepository<TaskReview, UUID> {
 
    Optional<TaskReview> findByTaskIdAndEmployeeIdAndReviewedBy(UUID taskId, String employeeId, String reviewedBy);
 
    List<TaskReview> findByTaskId(UUID taskId);

	List<TaskReview> findByEmployeeId(String employeeId);

	List<TaskReview> findAllByOrderByCreatedAtDesc();
}