package com.thrikaal.repo;

import com.thrikaal.entity.EventNotificationLog;

import feign.Param;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventNotificationLogRepository extends JpaRepository<EventNotificationLog,Long> {
    boolean existsByEventIdAndEmployeeId(Long eventId, String employeeId);

    void deleteByEventId(Long eventId);
    
    @Query("""
            SELECT l, n
            FROM EventNotificationLog l
            JOIN EventNotification n
                ON l.eventNotificationId = n.id
            WHERE l.employeeId = :employeeId
            AND n.active = true
            ORDER BY l.createdAt DESC
        """)
        List<Object[]> findNotificationsByEmployeeId(@Param("employeeId") String employeeId);
}
