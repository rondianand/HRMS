package com.thrikaal.controller;

import com.thrikaal.dto.*;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.EventService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller responsible for managing administrative Event operations.
 *
 * This controller provides endpoints for: - Creating organization-wide events -
 * Updating existing events - Deleting events - Fetching event details -
 * Retrieving events created by the authenticated admin
 *
 * Business Responsibility: - Only authenticated users (typically admins) can
 * perform event modifications. - Event operations may trigger notification
 * workflows.
 *
 * Base URL: /api/events
 */
@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Slf4j
public class AdminEventController {

	private final EventService eventService;

	/**
	 * Creates a new event and triggers related notifications.
	 *
	 * Business Flow: - Validates authenticated user - Logs request details -
	 * Delegates event creation to service layer - Notification dispatch handled in
	 * service layer
	 *
	 * @param request Event creation payload
	 * @param user    Authenticated user
	 * @return Success message
	 */
	@PostMapping("/create")
	public ResponseEntity<String> createEvent(@Valid @RequestBody AdminEventRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {

		validateAuth(user);

		log.info("Create event request received by [{}]", user.getEmployeeId());

		eventService.createEvent(request, user.getEmployeeId());

		log.info("Event created successfully by [{}]", user.getEmployeeId());

		return ResponseEntity.ok("Event created & notifications sent");
	}

	/**
	 * Retrieves all events available in the system.
	 *
	 * @param user Authenticated user
	 * @return List of EventResponseDTO
	 */
	@GetMapping("/getAll")
	public ResponseEntity<List<EventResponseDTO>> getAllEvents(@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetching all events requested by [{}]", user.getEmployeeId());

		List<EventResponseDTO> list = eventService.getEvents();

		log.info("Fetched [{}] events for user [{}]", list.size(), user.getEmployeeId());

		return ResponseEntity.ok(list);
	}

	/**
	 * Retrieves a specific event by its ID.
	 *
	 * @param eventId Event identifier
	 * @param user    Authenticated user
	 * @return EventResponseDTO wrapped in ResponseEntity
	 */
	@GetMapping("/getEvent/{eventId}")
	public ResponseEntity<EventResponseDTO> getById(@PathVariable Long eventId,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetching event [{}] requested by [{}]", eventId, user.getEmployeeId());

		return eventService.getEventById(eventId);
	}

	/**
	 * Updates an existing event and triggers updated notifications if required.
	 *
	 * @param eventId Event identifier
	 * @param request Updated event payload
	 * @param user    Authenticated user
	 * @return Success message
	 */
	@PutMapping("/update/{eventId}")
	public ResponseEntity<String> update(@PathVariable Long eventId, @Valid @RequestBody AdminEventRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Update event [{}] requested by [{}]", eventId, user.getEmployeeId());
		eventService.updateEvent(eventId, request, user.getEmployeeId());

		return ResponseEntity.ok("Event Updated & notifications sent");
	}

	/**
	 * Deletes an event and notifies relevant users.
	 *
	 * @param eventId Event identifier
	 * @param user    Authenticated user
	 * @return Success message
	 */
	@DeleteMapping("/deleteEvent/{eventId}")
	public ResponseEntity<String> delete(@PathVariable Long eventId, @AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.warn("Delete event [{}] requested by [{}]", eventId, user.getEmployeeId());

		eventService.deleteEvent(eventId, user.getEmployeeId());

		return ResponseEntity.ok("Event Deleted & notifications sent");
	}

	/**
	 * Retrieves events created by the authenticated user.
	 *
	 * @param user Authenticated user
	 * @return List of EventResponseDTO
	 */
	@GetMapping("/getAllEvents")
	public List<EventResponseDTO> getMyEvents(@AuthenticationPrincipal CurrentUser user) {
		return eventService.getMyEvents(user.getEmployeeId());
	}

	/**
	 * Validates authentication of the current user.
	 *
	 * @param user Current authenticated user
	 * @throws UnauthorizedException if authentication details are missing
	 */
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedException("Authentication required");
		}
	}
}