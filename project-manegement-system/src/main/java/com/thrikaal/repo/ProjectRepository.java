package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.Project;

public interface ProjectRepository extends JpaRepository<Project, Long>{

}