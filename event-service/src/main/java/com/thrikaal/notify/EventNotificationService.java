package com.thrikaal.notify;

import com.thrikaal.entity.EventNotification;
import com.thrikaal.entity.EventNotificationLog;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.repo.EventNotificationLogRepository;
import com.thrikaal.repo.EventNotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EventNotificationService {

    private final EventNotificationRepository notificationRepository;
    private final EventNotificationLogRepository notificationLogRepository;
    private final UserServiceClient userServiceClient;

    @Transactional
    public void sendEventNotification(
            String employeeId,
            String title,
            String message,
            Long eventId,
            LocalDate eventDate
    ) {

        // 1️⃣ EventNotification (ONE per event)
        EventNotification notification =
                notificationRepository.findByEventId(eventId)
                        .orElseGet(() -> EventNotification.builder()
                                .eventId(eventId)
                                .createdAt(LocalDateTime.now())
                                .build()
                        );

        // update same row
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setEventDate(eventDate);

        notificationRepository.save(notification);

        // 2️⃣ EventNotificationLog (ONE per employee per event)
        boolean exists = notificationLogRepository
                .existsByEventIdAndEmployeeId(eventId, employeeId);

        if (!exists) {
            notificationLogRepository.save(
                    EventNotificationLog.builder()
                            .eventId(eventId)
                            .employeeId(employeeId)
                            .readStatus(false)
                            .build()
            );
        }
    }


}
