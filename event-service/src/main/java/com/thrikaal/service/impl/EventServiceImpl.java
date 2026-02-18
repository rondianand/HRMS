package com.thrikaal.service.impl;

import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.AuditRequest;
import com.thrikaal.dto.EmailRequestDTO;
import com.thrikaal.dto.EmployeeNotificationResponseDTO;
import com.thrikaal.dto.EventResponseDTO;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.UserDTO;
import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventRecipient;
import com.thrikaal.enums.EventStatus;
import com.thrikaal.enums.MeetingType;
import com.thrikaal.exception.*;
import com.thrikaal.feign.AuditFeignClient;
import com.thrikaal.feign.NotificationClient;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.notify.EmailService;
import com.thrikaal.notify.EventAsyncService;
import com.thrikaal.notify.EventEmailTemplate;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventServiceImpl implements EventService {

   private final EventRepository eventRepository;
	private final UserServiceClient userServiceClient;
	private final EventRecepientRepository eventRecepientRepository;
	private final NotificationClient notificationClient;
	private final AuditFeignClient auditFeignClient;
	private final EventAsyncService eventAsyncService;

	
	private String getCurrentEmployeeId() {
	    return CurrentUser.getCurrentUser().getEmployeeId();
	}

	private String getCurrentUserRole() {
	    return CurrentUser.getCurrentUser()
	            .getAuthorities()
	            .stream()
	            .findFirst()
	            .map(a -> a.getAuthority())
	            .orElse("UNKNOWN");
	}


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

		List<UserDTO> users = resolveTargetUsers(request);
		eventAsyncService.notifyUsers(event, users, "New Event Created", createdBy);

		String subject =  "Event Created " + event.getTitle();
        String content = EventEmailTemplate.buildEventMail(event);
		 // send notification-service call once
		
		 try {
	            Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

	            NotificationTeamDto dto = NotificationTeamDto.builder()
	                    .employeeIds(employeeIds)
	                    .createdBy(createdBy)
	                    .title(subject)
	                    .message(content)
	                    .build();

	            notificationClient.createNotificationForTeamServices(dto);

	        } catch (Exception ex) {
	            log.error("notification-service call failed", ex);
	        }


		 // ================= AUDIT =================
        try {

            auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("CREATE")
                            .user(getCurrentEmployeeId())
                            .role(getCurrentUserRole())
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
		eventRecepientRepository.flush(); // IMPORTANT: ensures delete executes before insert
		List<UserDTO> users = resolveTargetUsers(request);
		//saveRecipients(event, users);
		eventAsyncService.notifyUsers(event, users, " Event Updated", createdBy);
		
		String subject =  "Event Updated " + event.getTitle();
        String content = EventEmailTemplate.buildEventMail(event);
		 // send notification-service call once
        try {
            Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

            NotificationTeamDto dto = NotificationTeamDto.builder()
                    .employeeIds(employeeIds)
                    .createdBy(createdBy)
                    .title(subject)
                    .message(content)
                    .build();

            notificationClient.createNotificationForTeamServices(dto);

        } catch (Exception ex) {
            log.error("notification-service call failed", ex);
        }

		 // ================= AUDIT =================
        try {
        	
        	auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("UPDATE")
                            .user(getCurrentEmployeeId())
                            .role(getCurrentUserRole())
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
	
	private void saveRecipients(Event event, List<UserDTO> users) {
	    List<EventRecipient> recipients = users.stream()
	            .map(u -> EventRecipient.builder()
	                    .event(event)
	                    .employeeId(u.getEmployeeId())
	                    .assignedAt(LocalDateTime.now())
	                    .viewed(false)
	                    .build())
	            .toList();

	    eventRecepientRepository.saveAll(recipients);
	}


	@Transactional
	@Override
	public void deleteEvent(Long eventId, String createdBy) {

	    log.info("Deleting event [{}]", eventId);

	    Event event = eventRepository.findById(eventId)
	            .orElseThrow(() -> new EventNotFoundException(eventId));

	    // 🔹 Extract required data BEFORE delete
	    List<String> employeeIds2 = eventRecepientRepository.findByEventId(eventId)
	            .stream()
	            .map(EventRecipient::getEmployeeId)
	            .toList();

	    List<UserDTO> users = fetchUsersFromUserService(employeeIds2);
	    eventAsyncService.notifyUsersOnDelete(event, users, employeeIds2, createdBy);


	    // 🔹 Now delete safely
	    eventRecepientRepository.deleteAllByEvent(event);
	    eventRepository.delete(event);


	    log.info("Event [{}] deleted successfully", eventId);
	    
	    String subject =  "Event Updated " + event.getTitle();
        String content = EventEmailTemplate.buildEventMail(event);
		 // send notification-service call once
		
		 try {
	            Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

	            NotificationTeamDto dto = NotificationTeamDto.builder()
	                    .employeeIds(employeeIds)
	                    .createdBy(createdBy)
	                    .title(subject)
	                    .message(content)
	                    .build();

	            notificationClient.createNotificationForTeamServices(dto);

	        } catch (Exception ex) {
	            log.error("notification-service call failed", ex);
	        }

		 // ================= AUDIT =================
        try {

        	auditFeignClient.logAudit(
                    AuditRequest.builder()
                            .level("DELETE")
                            .user(getCurrentEmployeeId())
                            .role(getCurrentUserRole())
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

}
