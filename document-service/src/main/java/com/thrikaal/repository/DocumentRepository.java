package com.thrikaal.repository;

import com.thrikaal.entity.Document;
import com.thrikaal.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByEmployeeId(String employeeId);

    Optional<Document> findByIdAndEmployeeId(Long id, String employeeId);

    long countByEmployeeId(String employeeId);
    boolean existsByEmployeeIdAndDocumentType(String employeeId, DocumentType documentType);


}
