package com.thrikaal.repo;

import com.thrikaal.entity.EventNotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventNotificationLogRepository extends JpaRepository<EventNotificationLog,Long> {
    boolean existsByEventIdAndEmployeeId(Long eventId, String employeeId);

    void deleteByEventId(Long eventId);
}
