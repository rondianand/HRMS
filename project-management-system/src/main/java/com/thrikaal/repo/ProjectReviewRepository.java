package com.thrikaal.repo;

import com.thrikaal.entity.ProjectReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProjectReviewRepository extends JpaRepository<ProjectReview,Long> {

    List<ProjectReview> findByEmployeeId(String employeeId);
}
