package com.thrikaal.service.impl;

import com.thrikaal.dto.*;

import com.thrikaal.entity.Notification;
import com.thrikaal.entity.NotificationRecipient;
import com.thrikaal.enums.NotificationStatus;
import com.thrikaal.enums.TargetSelection;
import com.thrikaal.exception.InvalidNotificationTargetException;
import com.thrikaal.exception.NotificationNotFoundException;
import com.thrikaal.feign.AuditFeignClient;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.repo.NotificationRecipientRepository;
import com.thrikaal.repo.NotificationRepository;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * NotificationServiceImpl
 *
 * Core Business Service responsible for:
 * -------------------------------------------------- 1. Creating system-wide or
 * targeted notifications 2. Resolving recipients dynamically using User Service
 * 3. Managing notification delivery records 4. Tracking read/unread status per
 * employee 5. Supporting inter-service notification requests 6. Maintaining
 * audit trail for compliance
 *
 * Architecture Design: -------------------------------------------------- -
 * Notification (Parent Entity) - NotificationRecipient (Child Entity per
 * Employee)
 *
 * This design enables: - Multi-recipient notifications - Individual read
 * tracking - Scalable distribution
 *
 * Target Selection Strategies:
 * -------------------------------------------------- GLOBAL → All employees
 * TARGET → Specific employee IDs
 *
 * Cross-Service Communication:
 * -------------------------------------------------- - UserServiceClient →
 * Resolve employee data - AuditFeignClient → Audit logging
 *
 * Transactional boundaries ensure consistency between: Notification and
 * NotificationRecipient tables.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

	private final NotificationRepository notificationRepository;
	private final UserServiceClient userServiceClient;
	private final NotificationRecipientRepository notificationRecipientRepository;
	private final AuditFeignClient auditFeignClient;

	private String getCurrentEmployeeId() {
		return CurrentUser.getCurrentUser().getEmployeeId();
	}

	private String getCurrentUserRole() {
		return CurrentUser.getCurrentUser().getAuthorities().stream().findFirst().map(a -> a.getAuthority())
				.orElse("UNKNOWN");
	}

	/**
	 * Creates a notification and assigns recipients based on target selection.
	 *
	 * Business Flow: -------------------------------------------------- 1. Validate
	 * target selection 2. Persist Notification entity 3. Resolve target users via
	 * UserService 4. Create NotificationRecipient entries (one per user) 5. Log
	 * audit entry
	 *
	 * @param request   Notification payload
	 * @param createdBy Employee creating the notification
	 */
	@Transactional
	@Override
	public void createNotification(NotificationRequestDTO request, String createdBy) {
		// Ensures proper employee IDs are provided for TARGET selection
		validateTargetSelection(request);

		Notification notification = notificationRepository.save(Notification.builder().title(request.getTitle())
				.message(request.getMessage()).createdBy(createdBy).priority(request.getPriority()) // NORMAL / HIGH /
																									// URGENT
				.targetSelection(request.getTargetSelection()) // GLOBAL / STAFF / TARGET
				.active(true).createdAt(LocalDateTime.now()).build());

		// Dynamically resolves employees depending on GLOBAL or TARGET mode
		List<UserDTO> users = resolveTargetUsers(request);

		for (UserDTO user : users) {
			notificationRecipientRepository.save(NotificationRecipient.builder().employeeId(user.getEmployeeId())
					.viewed(false).assignedAt(LocalDateTime.now()).notification(notification).status(NotificationStatus.UNREAD).build());
		}

		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(AuditRequest.builder().level("CREATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("CREATE_NOTIFICATION")
					.message("Notification created successfully").module("NOTIFICATION").entity("Notification")
					.entityId(String.valueOf(notification.getId())).serviceName("notification-service")
					.details("{\"title\":\"" + request.getTitle() + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (CREATE_NOTIFICATION): {}", ex.getMessage());
		}
	}

	@Override
	public ResponseEntity<NotificationResponseDTO> getNotificationById(Long id) {

		Notification notification = notificationRepository.findById(id)
				.orElseThrow(() -> new NotificationNotFoundException("Notification not found"));

		NotificationResponseDTO dto = mapToResponse(notification);

		return ResponseEntity.ok(dto);
	}

	@Override
	public List<NotificationResponseDTO> getAllNotifications() {

		log.debug("Fetching all notifications");

		List<Notification> notifications = notificationRepository.findAllByOrderByCreatedAtDesc();

		log.info("Fetched {} notifications", notifications.size());

		return notifications.stream().map(this::mapToResponse).toList();
	}

	/**
	 * Updates existing notification.
	 *
	 * Strategy: -------------------------------------------------- - Update parent
	 * Notification entity - Delete old recipient records - Re-resolve users -
	 * Recreate recipient mappings
	 *
	 * This guarantees accurate delivery scope if target selection changes.
	 */
	@Transactional
	@Override
	public ResponseEntity<String> updateNotification(Long notificationId, NotificationRequestDTO request,
			String updatedBy) {

		log.info("Updating notification | id={}, updatedBy={}", notificationId, updatedBy);

		validateTargetSelection(request);

		Notification notification = notificationRepository.findById(notificationId).orElseThrow(() -> {
			log.warn("Notification not found for update | id={}", notificationId);
			return new NotificationNotFoundException("Notification not found: " + notificationId);
		});

		notification.setTitle(request.getTitle());
		notification.setMessage(request.getMessage());
		notification.setPriority(request.getPriority());
		notification.setTargetSelection(request.getTargetSelection());
		notification.setCreatedBy(updatedBy);

		notificationRepository.save(notification);
		notificationRecipientRepository.save(NotificationRecipient.builder().notification(notification).status(NotificationStatus.UNREAD).build());

		log.info("Notification updated | id={}", notificationId);

		// Remove previous recipient mappings to avoid stale delivery records
		notificationRecipientRepository.deleteByNotificationId(notificationId);
		log.debug("Old notification logs deleted | notificationId={}", notificationId);

		List<UserDTO> users = resolveTargetUsers(request);

		List<NotificationRecipient> recipients = users
				.stream().map(user -> NotificationRecipient.builder().notification(notification)
						.employeeId(user.getEmployeeId()).viewed(false).status(NotificationStatus.UNREAD).assignedAt(LocalDateTime.now()).build())
				.toList();

		notificationRecipientRepository.saveAll(recipients);

		log.info("New notification logs created | notificationId={}, userCount={}", notificationId, users.size());

		// ================= AUDIT =================
		try {

			auditFeignClient.logAudit(AuditRequest.builder().level("UPDATE").user(getCurrentEmployeeId())
					.role(getCurrentUserRole()).action("UPDATE_NOTIFICATION")
					.message("Notification updated successfully").module("NOTIFICATION").entity("Notification")
					.entityId(String.valueOf(notificationId)).serviceName("notification-service")
					.details("{\"title\":\"" + request.getTitle() + "\"}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (UPDATE_NOTIFICATION): {}", ex.getMessage());
		}

		return ResponseEntity.ok("Notification updated successfully");
	}

	/**
	 * Deletes a notification and all associated recipient records.
	 *
	 * Transactional to ensure: - Child records removed first - Parent entity
	 * removed after - Audit entry recorded
	 */
	@Transactional
	@Override
	public ResponseEntity<String> deleteNotification(Long notificationId) {

		log.warn("Deleting notification | id={}", notificationId);

		Notification notification = notificationRepository.findById(notificationId).orElseThrow(() -> {
			log.warn("Notification not found for delete | id={}", notificationId);
			return new NotificationNotFoundException("Notification not found: " + notificationId);
		});

		notificationRecipientRepository.deleteByNotificationId(notificationId);
		notificationRepository.delete(notification);

		log.info("Notification deleted | id={}", notificationId);
		// ================= AUDIT =================
		try {
			auditFeignClient.logAudit(
					AuditRequest.builder().level("DELETE").user(getCurrentEmployeeId()).role(getCurrentUserRole())

							.action("DELETE_NOTIFICATION").message("Notification deleted successfully")
							.module("NOTIFICATION").entity("Notification").entityId(String.valueOf(notificationId))
							.serviceName("notification-service").details("{}").build());

		} catch (Exception ex) {
			log.warn("Audit logging failed (DELETE_NOTIFICATION): {}", ex.getMessage());
		}
		return ResponseEntity.ok("Notification deleted successfully");
	}

	/**
	 * Retrieves read/unread status for all recipients of a specific notification.
	 *
	 * Enables admin-level visibility into: - Who has viewed the notification - Who
	 * has not yet read it
	 */
	@Override
	public ResponseEntity<List<NotificationUserStatusDTO>> getNotificationUserStatus(Long notificationId) {

		log.debug("Fetching notification user status | id={}", notificationId);

		List<NotificationRecipient> recipients = notificationRecipientRepository.findByNotificationId(notificationId);

		List<NotificationUserStatusDTO> response = recipients.stream().map(recipient -> {
			NotificationUserStatusDTO dto = new NotificationUserStatusDTO();
			dto.setEmployeeId(recipient.getEmployeeId());
			dto.setReadStatus(recipient.isViewed());
			return dto;
		}).toList();

		log.info("User status fetched | notificationId={}, count={}", notificationId, response.size());

		return ResponseEntity.ok(response);
	}

	private NotificationResponseDTO mapToResponse(Notification notification) {

		NotificationResponseDTO dto = new NotificationResponseDTO();

		dto.setId(notification.getId());
		dto.setTitle(notification.getTitle());
		dto.setMessage(notification.getMessage());
		dto.setPriority(notification.getPriority());
		dto.setTargetSelection(notification.getTargetSelection());
		dto.setActive(notification.isActive());
		dto.setCreatedAt(notification.getCreatedAt());

		long employeeCount = notificationRecipientRepository.countByNotificationId(notification.getId());

		dto.setEmployeeCount(employeeCount);

		return dto;
	}
	
	private NotificationResponseDTO mapToResponse(NotificationRecipient recipient) {

	    Notification notification = recipient.getNotification();

	    return NotificationResponseDTO.builder()
	            .id(notification.getId())
	            .title(notification.getTitle())
	            .message(notification.getMessage())
	            .priority(notification.getPriority())
	            .targetSelection(notification.getTargetSelection())
	            .active(notification.isActive())
	            .createdAt(notification.getCreatedAt())
	            .status(recipient.getStatus())   // ✅ VERY IMPORTANT
	            .build();
	}

	/**
	 * Validates target selection rules.
	 *
	 * Business Rule: - TARGET requires employeeIds list - GLOBAL does not require
	 * employeeIds
	 */
	private void validateTargetSelection(NotificationRequestDTO request) {

		if (request.getTargetSelection() == TargetSelection.TARGET) {

			if (request.getEmployeeIds() == null || request.getEmployeeIds().isEmpty()) {
				throw new InvalidNotificationTargetException(
						"Employee IDs are required when target selection is TARGET");
			}
		}
	}

	/**
	 * Resolves recipient users based on target selection.
	 *
	 * GLOBAL → Fetch all employees TARGET → Fetch only provided employee IDs
	 *
	 * Throws exception for invalid configuration.
	 */
	private List<UserDTO> resolveTargetUsers(NotificationRequestDTO request) {

		log.debug("Resolving target users | targetSelection={}", request.getTargetSelection());

		switch (request.getTargetSelection()) {

		case GLOBAL:
			return userServiceClient.getEmployees(null, null);

		case TARGET:
			if (request.getEmployeeIds() == null || request.getEmployeeIds().isEmpty()) {
				throw new InvalidNotificationTargetException("Employee IDs required for TARGET selection");
			}
			return userServiceClient.getEmployees(request.getEmployeeIds(), null);

		case DEPARTMENT:
			if (request.getDepartments() == null || request.getDepartments().isEmpty()) {
				throw new InvalidNotificationTargetException("Department required for TARGET selection");
			}
			return userServiceClient.getEmployees(null, request.getDepartments());
		default:
			log.error("Invalid target selection: {}", request.getTargetSelection());
			throw new InvalidNotificationTargetException("Invalid target selection");
		}
	}

	/**
	 * Retrieves all notifications assigned to a specific employee.
	 *
	 * Uses NotificationRecipient mapping table to fetch only relevant
	 * notifications.
	 */
	@Override
public List<NotificationResponseDTO> 
        getMyNotifications(String employeeId,
                           NotificationStatus status) {

    List<NotificationRecipient> recipients =
            notificationRecipientRepository
                    .findByEmployeeIdAndStatus(employeeId, status);

    recipients.sort(
        Comparator.comparing(NotificationRecipient::getAssignedAt)
                  .reversed()
    );

    return recipients.stream()
            .map(this::mapToResponse)   // pass recipient directly
            .toList();
}
	
	
	@Override
	@Transactional
	public void markAllAsRead(String employeeId) {

	    List<NotificationRecipient> recipients =
	            notificationRecipientRepository.findByEmployeeId(employeeId);

	    for (NotificationRecipient recipient : recipients) {
	        recipient.setStatus(NotificationStatus.READ);
	        recipient.setViewed(true);
	    }

	    notificationRecipientRepository.saveAll(recipients);
	}
	
	@Override
	public void markAsRead(String employeeId, Long notificationId) {
		// TODO Auto-generated method stub
		NotificationRecipient recipient = notificationRecipientRepository.findByEmployeeIdAndNotificationId(employeeId,notificationId).get();
 
		recipient.setStatus(NotificationStatus.READ);
		recipient.setViewed(true);
		notificationRecipientRepository.save(recipient);
	}

	/**
	 * Lightweight notification creation used internally by other services.
	 *
	 * Used by: - Task Service - Team Service - Review Service
	 *
	 * Creates: - Single Notification - Single Recipient entry
	 *
	 * No audit logging (service-triggered event).
	 */
	@Override
	@Transactional
	public void createNotificationForServices(NotificationDto dto) {

		Notification notification = Notification.builder().title(dto.getTitle()).message(dto.getMessage())
				.createdBy(dto.getCreatedBy()).createdAt(LocalDateTime.now()).active(true).build();

		Notification savedNotification = notificationRepository.save(notification);

		NotificationRecipient recipient = NotificationRecipient.builder().employeeId(dto.getEmployeeId())
				.notification(savedNotification).viewed(false).status(NotificationStatus.UNREAD).assignedAt(LocalDateTime.now()).build();

		notificationRecipientRepository.save(recipient);
	}

	/**
	 * Bulk notification creation for multiple employees.
	 *
	 * Used for: - Team updates - Task assignments to teams
	 *
	 * Strategy: - Create one Notification entity - Create multiple
	 * NotificationRecipient entries - Batch save for performance optimization
	 */
	@Override
	public void createNotificationForTeamServices(NotificationTeamDto dto) {
		Notification notification = Notification.builder().title(dto.getTitle()).message(dto.getMessage())
				.createdBy(dto.getCreatedBy()).createdAt(LocalDateTime.now()).active(true).build();

		Notification savedNotification = notificationRepository.save(notification);

		/** 2️) Create recipients for ALL employees */
		Set<NotificationRecipient> recipients = new HashSet<>();

		for (String employeeId : dto.getEmployeeIds()) {

			NotificationRecipient recipient = NotificationRecipient.builder().employeeId(employeeId)
					.notification(savedNotification).viewed(false).status(NotificationStatus.UNREAD).assignedAt(LocalDateTime.now()).build();

			recipients.add(recipient);
		}
		
		/** 3️) Save all recipients in batch */
		notificationRecipientRepository.saveAll(recipients);
	}
}