package com.thrikaal.repo;

import com.thrikaal.entity.EventNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EventNotificationRepository extends JpaRepository<EventNotification,Long> {
    Optional<EventNotification> findByEventId(Long eventId);

    void deleteByEventId(Long eventId);
}
