package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import com.thrikaal.entity.Attachment;

/**
 * Repository interface for managing Attachment entities.
 *
 * Provides standard CRUD operations such as: - save - findById - findAll -
 * delete
 *
 * Additional custom query methods can be added here if attachment-specific
 * lookups are required in future.
 */
public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
}
