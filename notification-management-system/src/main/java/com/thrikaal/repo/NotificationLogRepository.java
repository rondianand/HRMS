package com.thrikaal.repo;

import com.thrikaal.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationLogRepository
        extends JpaRepository<NotificationLog, Long> {

    void deleteByNotificationId(Long notificationId);

    List<NotificationLog> findByNotificationId(Long notificationId);

    long countByNotificationId(Long notificationId);
}
