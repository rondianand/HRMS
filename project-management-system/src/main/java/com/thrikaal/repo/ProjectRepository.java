package com.thrikaal.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long>{
	@Query("SELECT p FROM Project p LEFT JOIN FETCH p.documents")
    List<Project> findAllWithDocuments();
}