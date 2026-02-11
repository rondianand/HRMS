package com.thrikaal.service.impl;


import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.EmailRequestDTO;
import com.thrikaal.dto.EmployeeNotificationResponseDTO;
import com.thrikaal.dto.EventResponseDTO;
import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventEmployee;
import com.thrikaal.entity.EventNotification;
import com.thrikaal.entity.EventNotificationLog;
import com.thrikaal.enums.EventStatus;
import com.thrikaal.enums.MeetingType;
import com.thrikaal.exception.*;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.notify.EmailService;
import com.thrikaal.notify.EventEmailTemplate;
import com.thrikaal.notify.EventNotificationService;
import com.thrikaal.repo.EventEmployeeRepository;
import com.thrikaal.repo.EventNotificationLogRepository;
import com.thrikaal.repo.EventNotificationRepository;
import com.thrikaal.repo.EventRepository;
import com.thrikaal.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventServiceImpl  implements EventService {

    private final EventRepository eventRepository;
    private final EventEmployeeRepository eventEmployeeRepository;
    private final EventNotificationService notificationService;
    private final EmailService emailService;
    private final UserServiceClient userServiceClient;
    private final EventNotificationRepository eventNotificationRepository;
    private final EventNotificationLogRepository eventNotificationLogRepository;

    // =====================================================
    // CREATE EVENT
    // =====================================================
    @Async
    @Transactional
    @Override
    public void createEvent(AdminEventRequestDTO request, String createdBy) {

        log.info("Creating event by [{}]", createdBy);

        validateEvent(request);

        Event event = Event.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .startDate(request.getStartDate())
                .startTime(request.getStartTime())
                .endDate(request.getEndDate())
                .endTime(request.getEndTime())
                .priority(request.getPriority())
                .category(request.getCategory())
                .targetType(request.getTargetType())
                .meetingType(request.getMeetingType())
                .meetingLink(request.getMeetingLink())
                .createdAt(LocalDateTime.now())
                .createdBy(createdBy)
                .status(EventStatus.UPCOMING) // default
                .build();

        // 🔥 Calculate initial status
        event.setStatus(calculateStatus(event));

        event = eventRepository.save(event);

        log.info("Event [{}] created with id [{}]", event.getTitle(), event.getId());

        notifyUsers(event, request, "New Event Created");

    }

    // =====================================================
    // UPDATE EVENT
    // =====================================================
    @Async
    @Transactional
    @Override
    public void updateEvent(Long eventId, AdminEventRequestDTO request, String updatedBy) {

        log.info("Updating event [{}] by [{}]", eventId, updatedBy);

        validateEvent(request);

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        // update fields
        event.setTitle(request.getTitle());
        event.setDescription(request.getDescription());
        event.setStartDate(request.getStartDate());
        event.setStartTime(request.getStartTime());
        event.setEndDate(request.getEndDate());
        event.setEndTime(request.getEndTime());
        event.setPriority(request.getPriority());
        event.setCategory(request.getCategory());
        event.setTargetType(request.getTargetType());
        event.setMeetingType(request.getMeetingType());
        event.setMeetingLink(request.getMeetingLink());
        event.setStatus(calculateStatus(event));

        eventRepository.save(event);

        // remove old mappings
        eventEmployeeRepository.deleteByEventId(eventId);

        // notify new users
        notifyUsers(event, request, "Event Updated");

    }

    // =====================================================
    // DELETE EVENT
    // =====================================================
    @Async
    @Transactional
    @Override
    public void deleteEvent(Long eventId) {

        log.info("Deleting event [{}]", eventId);

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        notifyUsersOnDelete(event);

        // 🔥 ORDER MATTERS
        eventEmployeeRepository.deleteByEventId(eventId);
        eventNotificationLogRepository.deleteByEventId(eventId);
        eventNotificationRepository.deleteByEventId(eventId);
        eventRepository.deleteById(eventId);

        log.info("Event [{}] deleted successfully", eventId);

    }




    // =====================================================
    // GET EVENT BY ID
    // =====================================================
    @Override
    public ResponseEntity<EventResponseDTO> getEventById(Long eventId) {

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        return ResponseEntity.ok(mapToResponseDTO(event));
    }

    // =====================================================
    // GET ALL EVENTS (LATEST FIRST)
    // =====================================================
    @Override
    public List<EventResponseDTO> getEvents() {

        List<Event> events = eventRepository.findAllByOrderByCreatedAtDesc();

        return events.stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    // =====================================================
    // STATUS CALCULATION
    // =====================================================
    private EventStatus calculateStatus(Event event) {

        if (event.getStartDate() == null || event.getEndDate() == null
                || event.getStartTime() == null || event.getEndTime() == null) {

            log.error("Invalid event date/time for event id [{}]", event.getId());
            throw new InvalidEventStateException("Event date/time configuration is invalid");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime start = LocalDateTime.of(event.getStartDate(), event.getStartTime());
        LocalDateTime end = LocalDateTime.of(event.getEndDate(), event.getEndTime());

        if (now.isBefore(start)) return EventStatus.UPCOMING;
        else if (!now.isAfter(end)) return EventStatus.ONGOING;
        else return EventStatus.COMPLETED;
    }

    // =====================================================
    // NOTIFY USERS (COMMON LOGIC)
    // =====================================================
    private void notifyUsers(Event event, AdminEventRequestDTO request, String messagePrefix) {

        log.info("Resolving users for event [{}]", event.getId());

        List<UserDTO> users = resolveTargetUsers(request);

        if (users.isEmpty()) {
            log.warn("No users found for event [{}]", event.getId());
            return;
        }

        // 🔥 build once, reuse everywhere
        String subject = messagePrefix + ": " + event.getTitle();
        String content = EventEmailTemplate.buildEventMail(event);

        for (UserDTO user : users) {
            try {
                // Mapping
                eventEmployeeRepository.save(
                        EventEmployee.builder()
                                .eventId(event.getId())
                                .employeeId(user.getEmployeeId())
                                .email(user.getEmail())
                                .department(user.getDepartment())
                                .build()
                );

                // In-app notification
                notificationService.sendEventNotification(
                        user.getEmployeeId(),
                        subject,
                        content,
                        event.getId(),
                        event.getStartDate()
                );

                // Email
                emailService.sendEmail(
                        EmailRequestDTO.builder()
                                .to(user.getEmail())
                                .subject(subject)
                                .body(content)
                                .build()
                );

            } catch (Exception ex) {
                log.error("Failed to notify user [{}] for event [{}]",
                        user.getEmployeeId(), event.getId(), ex);

                throw new NotificationDispatchException(
                        "Failed to notify users for event: " + event.getId(), ex);
            }
        }

        log.info("Successfully notified [{}] users for event [{}]",
                users.size(), event.getId());
    }

    private void notifyUsersOnDelete(Event event) {

        log.info("Notifying users about cancellation of event [{}]", event.getId());

        List<UserDTO> users;

        try {
            switch (event.getTargetType()) {
                case ALL -> users = userServiceClient.getEmployees(null, null);
                case SELECTED -> users = userServiceClient.getEmployees(
                        eventEmployeeRepository.findEmployeeIdsByEventId(event.getId()), null);
                case DEPARTMENT -> users = userServiceClient.getEmployees(
                        null, eventEmployeeRepository.findDepartmentsByEventId(event.getId()));
                default -> throw new InvalidEventStateException("Invalid target type");
            }
        } catch (Exception ex) {
            log.error("Failed to resolve users for event deletion [{}]", event.getId(), ex);
            throw new UserServiceException("Failed to resolve users during event deletion");
        }

        if (users.isEmpty()) {
            log.warn("No users to notify for deleted event [{}]", event.getId());
            return;
        }

        String subject = "❌ Event Cancelled: " + event.getTitle();
        String content = EventEmailTemplate.buildEventCancelledMail(event);

        for (UserDTO user : users) {
            try {
                notificationService.sendEventNotification(
                        user.getEmployeeId(),
                        subject,
                        content,
                        event.getId(),
                        event.getStartDate()
                );

                emailService.sendEmail(
                        EmailRequestDTO.builder()
                                .to(user.getEmail())
                                .subject(subject)
                                .body(content)
                                .build()
                );
            } catch (Exception ex) {
                log.error("Failed to send cancellation notice to [{}]",
                        user.getEmployeeId(), ex);
            }
        }

        log.info("Event [{}] cancellation sent to [{}] users",
                event.getId(), users.size());
    }


    // =====================================================
    // TARGET USERS
    // =====================================================
    private List<UserDTO> resolveTargetUsers(AdminEventRequestDTO request) {

        switch (request.getTargetType()) {
            case ALL:
                return userServiceClient.getEmployees(null, null);
            case SELECTED:
                return userServiceClient.getEmployees(request.getEmployeeIds(), null);
            case DEPARTMENT:
                return userServiceClient.getEmployees(null, request.getDepartments());
            default:
                throw new UserServiceException("Failed to fetch users from user-service");
        }
    }

    // =====================================================
    // VALIDATION
    // =====================================================
    private void validateEvent(AdminEventRequestDTO request) {

        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new InvalidEventException("Start date must be before end date");
        }

        if (request.getStartDate().isEqual(request.getEndDate())
                && request.getStartTime().isAfter(request.getEndTime())) {
            throw new InvalidEventException("Start time must be before end time");
        }

        if (request.getMeetingType() == null) {
            throw new InvalidEventException("Meeting type is required");
        }

        if (request.getMeetingType() == MeetingType.VIRTUAL
                && (request.getMeetingLink() == null || request.getMeetingLink().isBlank())) {
            throw new InvalidEventException("Meeting link required for virtual meetings");
        }

        if (request.getMeetingType() == MeetingType.PHYSICAL
                && (request.getMeetingLink() == null || request.getMeetingLink().isBlank())) {
            throw new InvalidEventException("Location is required for physical meetings");
        }
    }

    // =====================================================
    // SCHEDULER TO UPDATE STATUS
    // =====================================================
    @Scheduled(fixedRate = 60000) // every 1 min
    @Transactional
    public void updateEventStatus() {

        List<Event> events = eventRepository.findAll();

        for (Event event : events) {

            EventStatus newStatus = calculateStatus(event);

            if (event.getStatus() != newStatus) {
                event.setStatus(newStatus);
                eventRepository.save(event);
                log.info("Event [{}] status updated to [{}]", event.getTitle(), newStatus);
            }
        }
    }
    
    
//    @Override
//    public List<EventResponseDTO> getAllEventsByEmployeeId(String employeeId) {
//
//    	// 1️⃣ Check employee exists in mapping table
//        if (!eventEmployeeRepository.existsByEmployeeId(employeeId)) {
//            log.info("Employee {} has no events mapped", employeeId);
//            return List.of();
//        }
//
//        // 2️⃣ Get eventIds from event_employee
//        List<Long> eventIds =
//                eventEmployeeRepository.findEventIdByEmployeeId(employeeId);
////
////        if (eventIds.isEmpty()) {
////            return List.of();
////        }
//
//        // 3️⃣ Fetch events using eventIds
//        List<Event> events =
//                eventRepository.findByIdIn(eventIds);
//
//        // 4️⃣ Map to response
//        return events.stream()
//                .map(this::mapToResponseDTO)
//                .toList();
//    }
//   
    
    
    
    @Override
    public List<EmployeeNotificationResponseDTO> getNotificationsByEmployeeId(String employeeId) {

        List<Object[]> results =
        		eventNotificationLogRepository.findNotificationsByEmployeeId(employeeId);

        if (results.isEmpty()) {
            log.info("No notifications found for employee {}", employeeId);
            return List.of();
        }

        return results.stream()
                .map((Object[] obj) -> {

                    EventNotificationLog logEntity = (EventNotificationLog) obj[0];
                    EventNotification notification = (EventNotification) obj[1];

                    return EmployeeNotificationResponseDTO.builder()
                            .notificationId(notification.getId())
                            .title(notification.getTitle())
                            .message(notification.getMessage())
                            .eventId(notification.getEventId())
                            .eventDate(notification.getEventDate())
                            .readStatus(logEntity.isReadStatus())
                            .createdAt(logEntity.getCreatedAt())
                            .build();
                })
                .toList();

    }

    // =====================================================
    // MAPPING HELPER
    // =====================================================
    private EventResponseDTO mapToResponseDTO(Event event) {

        if (event == null) {
            log.error("Attempted to map null event");
            throw new InvalidEventStateException("Event data is corrupted");
        }


        EventResponseDTO dto = new EventResponseDTO();
        dto.setId(event.getId());
        dto.setTitle(event.getTitle());
        dto.setDescription(event.getDescription());
        dto.setStartDate(event.getStartDate());
        dto.setStartTime(event.getStartTime());
        dto.setEndDate(event.getEndDate());
        dto.setEndTime(event.getEndTime());
        dto.setPriority(event.getPriority());
        dto.setCategory(event.getCategory());

        return dto;
    }
}
