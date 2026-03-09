package com.thrikaal.repo;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.thrikaal.entity.PerformanceReview;

public interface PerformanceReviewRepository 
        extends JpaRepository<PerformanceReview, Long> {

    List<PerformanceReview> findByEmployeeId(String employeeId);
}