package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.ProjectDocument;

public interface ProjectDocumentRepository extends JpaRepository<ProjectDocument, Long> {

}
