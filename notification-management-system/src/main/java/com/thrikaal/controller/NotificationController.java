package com.thrikaal.controller;

import com.thrikaal.dto.*;
import com.thrikaal.enums.NotificationStatus;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller responsible for managing Notification operations.
 *
 * This controller handles: - Creating notifications - Updating notifications -
 * Deleting notifications - Fetching notifications - Retrieving notification
 * user status - Internal service-to-service notification communication
 *
 * All user-driven endpoints require authentication validation.
 *
 * Base URL: /api/notifications
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

	private final NotificationService notificationService;

	/**
	 * Creates a new notification.
	 *
	 * Business Flow: - Validates authenticated user - Logs creation request -
	 * Delegates to service layer
	 *
	 * @param request Notification creation payload
	 * @param user    Authenticated user
	 * @return Success response message
	 */
	@PostMapping("/create")
	public ResponseEntity<String> createNotification(@Valid @RequestBody NotificationRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Create notification requested by [{}]", user.getEmployeeId());

		notificationService.createNotification(request, user.getEmployeeId());

		log.info("Notification created successfully by [{}]", user.getEmployeeId());

		return ResponseEntity.ok("Notification created successfully");
	}

	/**
	 * Retrieves a notification by its ID.
	 *
	 * @param id   Notification identifier
	 * @param user Authenticated user
	 * @return NotificationResponseDTO wrapped in ResponseEntity
	 */
	@GetMapping("/get/{id}")
	public ResponseEntity<NotificationResponseDTO> getById(@PathVariable Long id,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.getNotificationById(id);
	}

	/**
	 * Retrieves all notifications in the system.
	 *
	 * @param user Authenticated user
	 * @return List of NotificationResponseDTO
	 */
	@GetMapping("/getAll")
	public ResponseEntity<List<NotificationResponseDTO>> getAll(@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch all notifications requested by [{}]", user.getEmployeeId());

		List<NotificationResponseDTO> list = notificationService.getAllNotifications();

		log.info("Fetched [{}] notifications for [{}]", list.size(), user.getEmployeeId());

		return ResponseEntity.ok(list);
	}

	/**
	 * Marks all notifications as READ for authenticated user
	 */
	@PutMapping("/markAllRead")
	public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal CurrentUser user) {

		notificationService.markAllAsRead(user.getEmployeeId());

		return ResponseEntity.ok().build();
	}

	@PutMapping("/markRead/{notificationId}")
	public ResponseEntity<Void> markRead(@PathVariable Long notificationId, @AuthenticationPrincipal CurrentUser user) {

		notificationService.markAsRead(user.getEmployeeId(), notificationId);

		return ResponseEntity.ok().build();
	}

	/**
	 * Retrieves notifications specific to the authenticated user.
	 *
	 * @param user Authenticated user
	 * @return List of NotificationResponseDTO
	 */
	@GetMapping("/getMyNotifications")
	public List<NotificationResponseDTO> getMyNotifications(@AuthenticationPrincipal CurrentUser user,
			@RequestParam(required = false) NotificationStatus status) {

		return notificationService.getMyNotifications(user.getEmployeeId(), status);
	}

	/**
	 * Updates an existing notification.
	 *
	 * @param id      Notification identifier
	 * @param request Updated notification payload
	 * @param user    Authenticated user
	 * @return Success response message
	 */
	@PutMapping("/update/{id}")
	public ResponseEntity<String> update(@PathVariable Long id, @Valid @RequestBody NotificationRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Update notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.updateNotification(id, request, user.getEmployeeId());
	}

	/**
	 * Deletes a notification by its ID.
	 *
	 * @param id   Notification identifier
	 * @param user Authenticated user
	 * @return Success response message
	 */
	@DeleteMapping("/delete/{id}")
	public ResponseEntity<String> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.warn("Delete notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.deleteNotification(id);
	}

	/**
	 * Retrieves user status details for a specific notification.
	 *
	 * Example: Seen / Unseen / Acknowledged users.
	 *
	 * @param id   Notification identifier
	 * @param user Authenticated user
	 * @return List of NotificationUserStatusDTO
	 */
	@GetMapping("/users/{id}")
	public ResponseEntity<List<NotificationUserStatusDTO>> userStatus(@PathVariable Long id,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch notification user status [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.getNotificationUserStatus(id);
	}

	/**
	 * Internal service-to-service endpoint for creating notifications.
	 *
	 * This endpoint is intended for inter-microservice communication and does not
	 * require user authentication.
	 *
	 * @param dto Notification payload from another service
	 */
	@PostMapping("/service")
	public void createNotificationForServices(@RequestBody NotificationDto dto) {
		notificationService.createNotificationForServices(dto);
	}

	/**
	 * Internal service-to-service endpoint for creating team-based notifications.
	 *
	 * @param dto Team notification payload
	 */
	@PostMapping("/service/team")
	void createNotificationForTeamServices(@RequestBody NotificationTeamDto dto) {
		notificationService.createNotificationForTeamServices(dto);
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