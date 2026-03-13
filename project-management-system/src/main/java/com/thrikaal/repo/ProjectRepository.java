package com.thrikaal.repo;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thrikaal.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {
	@Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.documents WHERE p.isActive = true")
	List<Project> findAllActiveWithDocuments();

	Optional<Project> findByProjectCodeAndIsActiveTrue(String projectCode);

	List<Project> findByIsActiveTrue();

	Optional<Project> findByProjectCode(String projectCode);
	
	
	 @Query("""
			 SELECT p FROM Project p
			 WHERE p.isActive = true
			 AND (p.projectManagerId = :employeeId)
			 AND p.startDate BETWEEN :startDate AND :endDate
			 """)
			 List<Project> findActiveProjectsByManagerAndDateRange(
			         String employeeId,
			         LocalDate startDate,
			         LocalDate endDate);
	 
	 @Query("""
		       SELECT DISTINCT p
		       FROM Project p
		       LEFT JOIN FETCH p.documents
		       WHERE p.projectManagerId = :projectManagerId
		       AND p.isActive = true
		       ORDER BY p.createdAt DESC
		       """)
		List<Project> findLatestProjectsByManager(@Param("projectManagerId") String projectManagerId);
}