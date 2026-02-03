package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.Attachment;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
}