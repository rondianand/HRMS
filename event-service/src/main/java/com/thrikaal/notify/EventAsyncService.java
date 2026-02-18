package com.thrikaal.notify;



import java.time.LocalDateTime;

import java.util.List;


import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.thrikaal.dto.EmailRequestDTO;

import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventRecipient;

import com.thrikaal.repo.EventRecepientRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventAsyncService {

    private final EventRecepientRepository eventRecepientRepository;
    private final EmailService emailService;
    

    @Async("eventAsyncExecutor")
    public void notifyUsers(Event event, List<UserDTO> users, String messagePrefix, String createdBy) {

        if (users == null || users.isEmpty()) return;

        String subject = messagePrefix + ": " + event.getTitle();
        String content = EventEmailTemplate.buildEventMail(event);

        for (UserDTO user : users) {
            try {
                eventRecepientRepository.save(
                        EventRecipient.builder()
                                .event(event)
                                .assignedAt(LocalDateTime.now())
                                .employeeId(user.getEmployeeId())
                                .build()
                );

                emailService.sendEmail(
                        EmailRequestDTO.builder()
                                .to(user.getEmail())
                                .subject(subject)
                                .body(content)
                                .build()
                );
            } catch (Exception ex) {
                log.error("Email failed for {}", user.getEmployeeId(), ex);
            }
        }

    }

    @Async("eventAsyncExecutor")
    public void notifyUsersOnDelete(Event event, List<UserDTO> users, List<String> employeeIds, String createdBy) {

        if (employeeIds == null || employeeIds.isEmpty()) return;

        String subject = "❌ Event Cancelled: " + event.getTitle();
        String content = "The event has been cancelled.";

        for (UserDTO user : users) {
            try {
                emailService.sendEmail(
                        EmailRequestDTO.builder()
                                .to(user.getEmail())
                                .subject(subject)
                                .body(content)
                                .build()
                );
            } catch (Exception ex) {
                log.error("Cancel mail failed for {}", user.getEmployeeId(), ex);
            }
        }

    }
}
