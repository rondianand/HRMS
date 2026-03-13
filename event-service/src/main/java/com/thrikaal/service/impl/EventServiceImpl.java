package com.thrikaal.service.impl;

import com.thrikaal.dto.*;

import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventRecipient;
import com.thrikaal.enums.EventStatus;
import com.thrikaal.enums.MeetingType;
import com.thrikaal.exception.*;
import com.thrikaal.feign.*;
import com.thrikaal.notify.EventAsyncService;
import com.thrikaal.notify.EventEmailTemplate;
import com.thrikaal.repo.EventRecepientRepository;
import com.thrikaal.repo.EventRepository;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.EventService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * EventServiceImpl
 *
 * Core business service responsible for:
 * ------------------------------------------------------------ 1. Creating,
 * updating, and deleting events 2. Resolving event recipients dynamically via
 * User Service 3. Sending async email notifications 4. Triggering system-wide
 * notifications via Notification Service 5. Maintaining audit trail via Audit
 * Service 6. Managing event lifecycle state (UPCOMING / ONGOING / COMPLETED)
 *
 * Architecture Overview:
 * ------------------------------------------------------------ This service
 * follows an Orchestrator Pattern in a microservices ecosystem and integrates
 * with:
 *
 * - User Service (recipient resolution) - Notification Service (in-app
 * notifications) - Audit Service (compliance logging)
 *
 * Design Characteristics:
 * ------------------------------------------------------------ - Parent (Event)
 * + Child (EventRecipient) relational mapping - Async email dispatch using
 * EventAsyncService - Transactional consistency for event + recipients -
 * Scheduled lifecycle state recalculation
 *
 * All critical operations are audit-aware and failure-tolerant.
 */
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
		return CurrentUser.getCurrentUser().getAuthorities().stream().findFirst().map(a -> a.getAuthority())
				.orElse("UNKNOWN");
	}

	/**
	 * Creates a new event and notifies target users.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Validate event configuration 2. Persist Event entity 3. Resolve target users
	 * (ALL / SELECTED / DEPARTMENT) 4. Trigger async email notifications 5. Send
	 * system notification via Notification Service 6. Log audit entry
	 *
	 * Default status is calculated dynamically based on date/time.
	 *
	 * @param request   Event creation request payload
	 * @param createdBy Employee ID of creator
	 */
	@Transactional
	@Override
	public void createEvent(AdminEventRequestDTO request, String createdBy) {

		log.info("Creating event by [{}]", createdBy);

		// Validate date/time consistency and meeting configuration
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
		// Asynchronous email notification dispatch (non-blocking)
		eventAsyncService.notifyUsers(event, users, "New Event Created", createdBy);

		String subject = "Event Created " + event.getTitle();
		String content = EventEmailTemplate.buildEventMail(event);
		// send notification-service call once
		// Create in-app notification via notification-service
		try {
			Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

			NotificationTeamDto dto = NotificationTeamDto.builder().employeeIds(employeeIds).createdBy(createdBy)
					.title(subject).message(content).build();

			notificationClient.createNotificationForTeamServices(dto);

		} catch (Exception ex) {
			log.error("notification-service call failed", ex);
		}

		// ================= AUDIT =================
		// Compliance logging via audit-service (non-critical failure tolerant)
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("CREATE_EVENT").message("Event created successfully")
					.module("EVENT").entity("Event").entityId(String.valueOf(event.getId()))
					.serviceName("event-service").details("{\"title\":\"" + event.getTitle() + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (CREATE_EVENT): {}", ex.getMessage());
		}
	}

	/**
	 * Updates existing event details and reassigns recipients.
	 *
	 * Strategy: ------------------------------------------------------------ -
	 * Validate request - Update event metadata - Recalculate lifecycle status -
	 * Remove old recipients - Resolve new recipients - Notify users asynchronously
	 * - Log audit entry
	 *
	 * Uses flush() to guarantee delete executes before re-insert.
	 */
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
		// Remove stale recipient mappings before reassignment
		eventRecepientRepository.deleteByEventId(eventId);
		eventRecepientRepository.flush(); // IMPORTANT: ensures delete executes before insert
		List<UserDTO> users = resolveTargetUsers(request);
		// saveRecipients(event, users);
		eventAsyncService.notifyUsers(event, users, " Event Updated", createdBy);

		String subject = "Event Updated " + event.getTitle();
		String content = EventEmailTemplate.buildEventMail(event);
		// send notification-service call once
		try {
			Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

			NotificationTeamDto dto = NotificationTeamDto.builder().employeeIds(employeeIds).createdBy(createdBy)
					.title(subject).message(content).build();

			notificationClient.createNotificationForTeamServices(dto);

		} catch (Exception ex) {
			log.error("notification-service call failed", ex);
		}

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("UPDATE_EVENT").message("Event updated successfully")
					.module("EVENT").entity("Event").entityId(String.valueOf(eventId)).serviceName("event-service")
					.details("{\"title\":\"" + event.getTitle() + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (UPDATE_EVENT): {}", ex.getMessage());
		}
	}

	@SuppressWarnings("unused")
	private void saveRecipients(Event event, List<UserDTO> users) {
		List<EventRecipient> recipients = users.stream().map(u -> EventRecipient.builder().event(event)
				.employeeId(u.getEmployeeId()).assignedAt(LocalDateTime.now()).viewed(false).build()).toList();

		eventRecepientRepository.saveAll(recipients);
	}

	/**
	 * Deletes an event and notifies affected users.
	 *
	 * Workflow: ------------------------------------------------------------ 1.
	 * Fetch event and recipients 2. Notify users about deletion 3. Delete recipient
	 * records 4. Delete event entity 5. Send system notification 6. Log audit entry
	 *
	 * Ensures referential integrity and proper communication before data removal.
	 */
	@Transactional
	@Override
	public void deleteEvent(Long eventId, String createdBy) {

		log.info("Deleting event [{}]", eventId);

		Event event = eventRepository.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));

		// Extract recipient data before deletion to enable notifications
		List<String> employeeIds2 = eventRecepientRepository.findByEventId(eventId).stream()
				.map(EventRecipient::getEmployeeId).toList();

		List<UserDTO> users = fetchUsersFromUserService(employeeIds2);
		eventAsyncService.notifyUsersOnDelete(event, users, employeeIds2, createdBy);

		eventRecepientRepository.deleteAllByEvent(event);
		eventRepository.delete(event);

		log.info("Event [{}] deleted successfully", eventId);

		log.info("Event [{}] deleted successfully", eventId);

		String subject = "Event Deleted " + event.getTitle();
		String content = EventEmailTemplate.buildEventMail(event);
		// send notification-service call once

		try {
			Set<String> employeeIds = users.stream().map(UserDTO::getEmployeeId).collect(Collectors.toSet());

			NotificationTeamDto dto = NotificationTeamDto.builder().employeeIds(employeeIds).createdBy(createdBy)
					.title(subject).message(content).build();

			notificationClient.createNotificationForTeamServices(dto);

		} catch (Exception ex) {
			log.error("notification-service call failed", ex);
		}

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("DELETE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("DELETE_EVENT").message("Event deleted successfully")
					.module("EVENT").entity("Event").entityId(String.valueOf(eventId)).serviceName("event-service")
					.details("{}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DELETE_EVENT): {}", ex.getMessage());
		}
	}

	/**
	 * Retrieves single event details by ID.
	 *
	 * @param eventId Unique event identifier
	 * @return EventResponseDTO
	 */
	@Override
	public ResponseEntity<EventResponseDTO> getEventById(Long eventId) {
		Event event = eventRepository.findById(eventId).orElseThrow(() -> new EventNotFoundException(eventId));
		return ResponseEntity.ok(mapToResponseDTO(event));
	}

	/**
	 * Retrieves all events ordered by creation date (descending).
	 *
	 * Used for admin dashboard or global event listing.
	 */
	@Override
	public List<EventResponseDTO> getEvents() {
		List<Event> events = eventRepository.findAllByOrderByCreatedAtDesc();
		return events.stream().map(this::mapToResponseDTO).collect(Collectors.toList());
	}

	/**
	 * Retrieves event-based notifications for a specific employee.
	 *
	 * Joins EventRecipient and Event entities to construct employee-facing
	 * notification DTO.
	 *
	 * Includes: - Title - Description - Event date - Read status - Assigned
	 * timestamp
	 *
	 * @param employeeId Employee identifier
	 * @return List of EmployeeNotificationResponseDTO
	 */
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

	/**
	 * Retrieves events assigned to a specific employee.
	 *
	 * Uses EventRecipient mapping table to fetch only relevant events.
	 *
	 * @param employeeId Employee identifier
	 * @return List of assigned events
	 */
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

	/**
	 * Fetches user details from User Service.
	 *
	 * Provides fault isolation by converting external service failures into domain
	 * exception.
	 */
	private List<UserDTO> fetchUsersFromUserService(List<String> employeeIds) {

		try {
			return userServiceClient.getEmployees(employeeIds, null);
		} catch (Exception ex) {
			log.error("Failed to fetch users from user-service for employeeIds {}", employeeIds, ex);
			throw new UserServiceException("Failed to fetch users from user-service");
		}
	}

	/**
	 * Maps Event entity to EventResponseDTO.
	 *
	 * Safely extracts recipient employee IDs. Throws InvalidEventStateException if
	 * event is null.
	 */
	private EventResponseDTO mapToResponseDTO(Event event) {

		if (event == null) {
			log.error("Attempted to map null event");
			throw new InvalidEventStateException("Event data is corrupted");
		}

		List<String> employeeIds = event.getRecipients() == null ? List.of()
				: event.getRecipients().stream().map(EventRecipient::getEmployeeId).toList();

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
		dto.setMeetingLink(event.getMeetingLink());
		dto.setEmployeeIds(employeeIds);

		return dto;
	}

	/**
	 * Resolves target users based on event target type.
	 *
	 * Target Types: ------------------------------------------------------------
	 * ALL → All employees SELECTED → Specific employee IDs DEPARTMENT → Employees
	 * from selected departments
	 *
	 * Delegates resolution to User Service.
	 */
	private List<UserDTO> resolveTargetUsers(AdminEventRequestDTO request) {

		return switch (request.getTargetType()) {
		case ALL -> userServiceClient.getEmployees(null, null);
		case SELECTED -> userServiceClient.getEmployees(request.getEmployeeIds(), null);
		case DEPARTMENT -> userServiceClient.getEmployees(null, request.getDepartments());
		default -> throw new UserServiceException("Failed to fetch users from user-service");
		};
	}

	/**
	 * Validates event configuration.
	 *
	 * Business Rules: ------------------------------------------------------------
	 * - Start date must be before end date - Start time must be before end time
	 * (same day) - Meeting type is mandatory - Virtual meeting requires link -
	 * Physical meeting requires location
	 *
	 * Throws InvalidEventException for invalid configurations.
	 */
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

	/**
	 * Calculates event lifecycle status.
	 *
	 * Status Logic: ------------------------------------------------------------
	 * UPCOMING → Current time is before start ONGOING → Current time between start
	 * and end COMPLETED → Current time after end
	 *
	 * Ensures event state remains time-accurate.
	 */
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

	/**
	 * Scheduled job to automatically update event lifecycle status.
	 *
	 * Runs every 60 seconds.
	 *
	 * Ensures: - UPCOMING → ONGOING transition - ONGOING → COMPLETED transition
	 *
	 * Maintains temporal accuracy without manual intervention.
	 */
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