package com.thrikaal.repo;

import java.util.*;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.TaskReview;

public interface TaskReviewRepository extends JpaRepository<TaskReview, Long> {

	Optional<TaskReview> findByTaskIdAndEmployeeIdAndReviewedBy(Long taskId, String employeeId, String reviewedBy);

	List<TaskReview> findByTaskId(UUID taskId);

	List<TaskReview> findByEmployeeId(String employeeId);

	List<TaskReview> findAllByOrderByCreatedAtDesc();
}