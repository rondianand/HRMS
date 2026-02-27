package com.thrikaal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long> {
	@Query("SELECT DISTINCT p FROM Project p LEFT JOIN FETCH p.documents WHERE p.isActive = true")
	List<Project> findAllActiveWithDocuments();

	Optional<Project> findByProjectCodeAndIsActiveTrue(String projectCode);

	List<Project> findByIsActiveTrue();

	Optional<Project> findByProjectCode(String projectCode);
	
	
}