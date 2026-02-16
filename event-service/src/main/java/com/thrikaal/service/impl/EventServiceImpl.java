package com.thrikaal.service.impl;

import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.EmailRequestDTO;
import com.thrikaal.dto.EmployeeNotificationResponseDTO;
import com.thrikaal.dto.EventResponseDTO;
import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventEmployee;
import com.thrikaal.entity.EventNotification;
import com.thrikaal.entity.EventNotificationLog;
import com.thrikaal.entity.EventRecipient;
import com.thrikaal.enums.EventStatus;
import com.thrikaal.enums.MeetingType;
import com.thrikaal.exception.*;
import com.thrikaal.feign.AuditFeignClient;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.notify.EmailService;
import com.thrikaal.notify.EventEmailTemplate;
import com.thrikaal.notify.EventNotificationService;
import com.thrikaal.repo.EventEmployeeRepository;
import com.thrikaal.repo.EventNotificationLogRepository;
import com.thrikaal.repo.EventNotificationRepository;
import com.thrikaal.repo.EventRecepientRepository;
import com.thrikaal.repo.EventRepository;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventServiceImpl implements EventService {

	private final EventRepository eventRepository;
	private final EmailService emailService;
	private final UserServiceClient userServiceClient;
	private final EventRecepientRepository eventRecepientRepository;
	private final NotificationClient notificationClient;
	private final AuditFeignClient auditFeignClient;

	CurrentUser user = CurrentUser.getCurrentUser();

    String role = user.getAuthorities().stream()
            .findFirst()
            .map(a -> a.getAuthority())
            .orElse("UNKNOWN");


	@Transactional
	@Override
	public void createEvent(AdminEventRequestDTO request, String createdBy) {

		log.info("Creating event by [{}]", createdBy);

		validateEvent(request);

		Event event = Event.builder().title(request.getTitle()).description(request.getDescription())
				.startDate(request.getStartDate()).startTime(request.getStartTime()).endDate(request.getEndDate())
				.endTime(request.getEndTime()).priority(request.getPriority()).category(request.getCategory())
				.targetType(request.getTargetType()).meetingType(request.getMeetingType())
				.meetingLink(request.getMeetingLink()).createdAt(LocalDateTime.now()).createdBy(createdBy)
				.status(EventStatus.UPCOMING) // default
				.build();

		event.setStatus(calculateStatus(event));

		event = eventRepository.save(event);

		log.info("Event [{}] created with id [{}]", event.getTitle(), event.getId());

		notifyUsers(event, request, "New Event Created", createdBy);

		 // ================= AUDIT =================
        try {

            auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("CREATE")
                            .user(user.getEmployeeId())
                            .role(role)
                            .action("CREATE_EVENT")
                            .message("Event created successfully")
                            .module("EVENT")
                            .entity("Event")
                            .entityId(String.valueOf(event.getId()))
                            .serviceName("event-service")
                            .details("{\"title\":\"" + event.getTitle() + "\"}")
                            .build()
            );

        } catch (Exception ex) {
            log.warn("Audit logging failed (CREATE_EVENT): {}", ex.getMessage());
        }


	}

	@Transactional
	@Override
	public void updateEvent(Long eventId, AdminEventRequestDTO request, String createdBy) {

		log.info("Updating event [{}] by [{}]", eventId, createdBy);

		validateEvent(request);

		Event event = eventRepository.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));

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
		eventRecepientRepository.deleteByEventId(eventId);

		// notify new users
		notifyUsers(event, request, "Event Updated", createdBy);

		 // ================= AUDIT =================
        try {
        	
        	auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("UPDATE")
                            .user(user.getEmployeeId())
                            .role(role)
                            .action("UPDATE_EVENT")
                            .message("Event updated successfully")
                            .module("EVENT")
                            .entity("Event")
                            .entityId(String.valueOf(eventId))
                            .serviceName("event-service")
                            .details("{\"title\":\"" + event.getTitle() + "\"}")
                            .build()
            );

        } catch (Exception ex) {
            log.warn("Audit logging failed (UPDATE_EVENT): {}", ex.getMessage());
        }

	}

	@Transactional
	@Override
	public void deleteEvent(Long eventId, String createdBy) {

	    log.info("Deleting event [{}]", eventId);

	    Event event = eventRepository.findById(eventId)
	            .orElseThrow(() -> new EventNotFoundException(eventId));

	    // 🔹 Extract required data BEFORE delete
	    List<String> employeeIds = eventRecepientRepository.findByEventId(eventId)
	            .stream()
	            .map(EventRecipient::getEmployeeId)
	            .toList();

	    // 🔹 Call async with SAFE data (not entity)
	    notifyUsersOnDelete(eventId, employeeIds, createdBy);

	    // 🔹 Now delete safely
	    eventRecepientRepository.deleteAllByEvent(event);
	    eventRepository.delete(event);


	    log.info("Event [{}] deleted successfully", eventId);

		 // ================= AUDIT =================
        try {

        	auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("DELETE")
                            .user(user.getEmployeeId())
                            .role(role)
                            .action("DELETE_EVENT")
                            .message("Event deleted successfully")
                            .module("EVENT")
                            .entity("Event")
                            .entityId(String.valueOf(eventId))
                            .serviceName("event-service")
                            .details("{}")
                            .build()
            );

        } catch (Exception ex) {
            log.warn("Audit logging failed (DELETE_EVENT): {}", ex.getMessage());
        }

	}


	@Override
	public ResponseEntity<EventResponseDTO> getEventById(Long eventId) {

		Event event = eventRepository.findById(eventId).orElseThrow(() -> new RuntimeException("Event not found"));

		return ResponseEntity.ok(mapToResponseDTO(event));
	}

	@Override
	public List<EventResponseDTO> getEvents() {

		List<Event> events = eventRepository.findAllByOrderByCreatedAtDesc();

		return events.stream().map(this::mapToResponseDTO).collect(Collectors.toList());
	}

	@Override
	public List<EmployeeNotificationResponseDTO> getNotificationsByEmployeeId(String employeeId) {

		List<Object[]> results = eventRecepientRepository.findNotificationsByEmployeeId(employeeId);

		List<EmployeeNotificationResponseDTO> responseList = new ArrayList<>();

		if (results == null || results.isEmpty()) {
			log.info("No notifications found for employee {}", employeeId);
			return responseList;
		}

		for (Object[] obj : results) {

			EventRecipient recipient = (EventRecipient) obj[0];
			Event event = (Event) obj[1];

			EmployeeNotificationResponseDTO dto = EmployeeNotificationResponseDTO.builder()
					.notificationId(event.getId()).title(event.getTitle()).message(event.getDescription())
					.eventId(event.getId()).eventDate(event.getStartDate()).readStatus(recipient.isViewed())
					.createdAt(recipient.getAssignedAt()).build();

			responseList.add(dto);
		}
		System.out.println(responseList);

		return responseList.reversed();

	}

	@Override
	public List<EventResponseDTO> getMyEvents(String employeeId) {
		List<EventRecipient> assigned = eventRecepientRepository.findByEmployeeId(employeeId);

		List<EventResponseDTO> responseList = new ArrayList<>();

		for (EventRecipient recipient : assigned) {

			Event event = recipient.getEvent();

			responseList.add(mapToResponseDTO(event));
		}

		return responseList.reversed();
	}

	private List<UserDTO> fetchUsersFromUserService(List<String> employeeIds) {

		try {
			return userServiceClient.getEmployees(employeeIds, null);
		} catch (Exception ex) {
			log.error("Failed to fetch users from user-service for employeeIds {}", employeeIds, ex);
			throw new UserServiceException("Failed to fetch users from user-service");
		}
	}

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

	private List<UserDTO> resolveTargetUsers(AdminEventRequestDTO request) {

		return switch (request.getTargetType()) {
		case ALL -> userServiceClient.getEmployees(null, null);
		case SELECTED -> userServiceClient.getEmployees(request.getEmployeeIds(), null);
		case DEPARTMENT -> userServiceClient.getEmployees(null, request.getDepartments());
		default -> throw new UserServiceException("Failed to fetch users from user-service");
		};
	}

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

	private EventStatus calculateStatus(Event event) {

		if (event.getStartDate() == null || event.getEndDate() == null || event.getStartTime() == null
				|| event.getEndTime() == null) {

			log.error("Invalid event date/time for event id [{}]", event.getId());
			throw new InvalidEventStateException("Event date/time configuration is invalid");
		}

		LocalDateTime now = LocalDateTime.now();
		LocalDateTime start = LocalDateTime.of(event.getStartDate(), event.getStartTime());
		LocalDateTime end = LocalDateTime.of(event.getEndDate(), event.getEndTime());

		if (now.isBefore(start))
			return EventStatus.UPCOMING;
		else if (!now.isAfter(end))
			return EventStatus.ONGOING;
		else
			return EventStatus.COMPLETED;
	}

	@Async
	private void notifyUsers(Event event, AdminEventRequestDTO request, String messagePrefix, String createdBy) {

		log.info("Resolving users for event [{}]", event.getId());

		List<UserDTO> users = resolveTargetUsers(request);

		if (users.isEmpty()) {
			log.warn("No users found for event [{}]", event.getId());
			return;
		}

		String subject = messagePrefix + ": " + event.getTitle();
		String content = EventEmailTemplate.buildEventMail(event);

		for (UserDTO user : users) {
			try {
				eventRecepientRepository.save(EventRecipient.builder().event(event).assignedAt(LocalDateTime.now())
						.employeeId(user.getEmployeeId()).build());
				emailService.sendEmail(
						EmailRequestDTO.builder().to(user.getEmail()).subject(subject).body(content).build());

			} catch (Exception ex) {
				log.error("Failed to notify user [{}] for event [{}]", user.getEmployeeId(), event.getId(), ex);

				throw new NotificationDispatchException("Failed to notify users for event: " + event.getId(), ex);
			}
		}

		// 3️⃣ Call Notification Microservice
		sendNotificationThroughClient(event, users, messagePrefix, createdBy);

		log.info("Successfully notified [{}] users for event [{}]", users.size(), event.getId());
	}

	@Async
private void notifyUsersOnDelete(Long eventId,
                                 List<String> employeeIds,
                                 String createdBy) {

    log.info("Notifying users about cancellation of event [{}]", eventId);

    if (employeeIds.isEmpty()) {
        log.warn("No recipients found for deleted event [{}]", eventId);
        return;
    }

    // Fetch event fresh (optional but safe)
    Event event = eventRepository.findById(eventId).orElse(null);

    // Fetch users
    List<UserDTO> users = fetchUsersFromUserService(employeeIds);

    if (users.isEmpty()) {
        log.warn("No users resolved for deleted event [{}]", eventId);
        return;
    }

    String subject = "❌ Event Cancelled";
    String content = "The event has been cancelled.";

    for (UserDTO user : users) {
        try {
            emailService.sendEmail(
                    EmailRequestDTO.builder()
                            .to(user.getEmail())
                            .subject(subject)
                            .body(content)
                            .build());
        } catch (Exception ex) {
            log.error("Failed to send cancellation notice to [{}]",
                    user.getEmployeeId(), ex);
        }
    }

    sendDeleteNotificationThroughClient(event, employeeIds, createdBy);

    log.info("Event [{}] deletion notification sent to [{}] users",
            eventId, users.size());
}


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

	private void sendNotificationThroughClient(Event event, List<UserDTO> users, String messagePrefix,
			String createdBy) {

		try {

			Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

			String formattedMessage =
	                buildEventDetailsMessage(event, messagePrefix);
			
			NotificationTeamDto dto = NotificationTeamDto.builder().employeeIds(employeeIds).createdBy(createdBy)
					.title(messagePrefix + ": " + event.getTitle())
					.message(formattedMessage).build();

			notificationClient.createNotificationForTeamServices(dto);

			log.info("Notification-service triggered for event [{}]", event.getId());

		} catch (Exception ex) {
			log.error("Failed to call notification-service for event [{}]", event.getId(), ex);
			throw new NotificationDispatchException("Failed to send notification via notification-service", ex);
		}
	}

	private void sendDeleteNotificationThroughClient(Event event, List<String> employeeIds, String createdBy) {

		try {
			
			 String formattedMessage =
		                buildEventDetailsMessage(event, "❌ Event Cancelled");

			NotificationTeamDto dto = NotificationTeamDto.builder().employeeIds(new HashSet<>(employeeIds))
					.createdBy(createdBy).title("Event Deleted: " + event.getTitle())
					.message(formattedMessage).build();

			notificationClient.createNotificationForTeamServices(dto);

			log.info("Notification-service triggered for deleted event [{}]", event.getId());

		} catch (Exception ex) {
			log.error("Failed to call notification-service for deleted event [{}]", event.getId(), ex);
			throw new NotificationDispatchException("Failed to send delete notification via notification-service", ex);
		}
	}
	
	private String buildEventDetailsMessage(Event event, String prefix) {

	    StringBuilder message = new StringBuilder();

	    message.append(prefix).append("\n\n");
	    message.append("📢 Event Details\n\n");

	    message.append("Title       : ").append(event.getTitle()).append("\n");
	    message.append("Description : ").append(event.getDescription()).append("\n");
	    message.append("Category    : ").append(event.getCategory()).append("\n");
	    message.append("Priority    : ").append(event.getPriority()).append("\n");

	    message.append("Start       : ")
	            .append(event.getStartDate()).append(" | ")
	            .append(event.getStartTime()).append("\n");

	    if (event.getEndDate() != null && event.getEndTime() != null) {
	        message.append("End         : ")
	                .append(event.getEndDate()).append(" | ")
	                .append(event.getEndTime()).append("\n");
	    }

	    message.append("Meeting Type: ").append(event.getMeetingType()).append("\n");

	    if (event.getMeetingLink() != null) {
	        message.append("Meeting Link: ").append(event.getMeetingLink()).append("\n");
	    }

	    return message.toString();
	}


}
