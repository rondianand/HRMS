package com.thrikaal.service.impl;

import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.NotificationRequestDTO;
import com.thrikaal.dto.NotificationResponseDTO;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.NotificationUserStatusDTO;
import com.thrikaal.dto.UserDTO;

import com.thrikaal.entity.Notification;
import com.thrikaal.entity.NotificationLog;
import com.thrikaal.entity.NotificationRecipient;
import com.thrikaal.enums.DocumentType;
import com.thrikaal.enums.TargetSelection;
import com.thrikaal.exception.InvalidNotificationTargetException;
import com.thrikaal.exception.NotificationNotFoundException;
import com.thrikaal.feign.UserServiceClient;
import com.thrikaal.repo.NotificationLogRepository;
import com.thrikaal.repo.NotificationRecipientRepository;
import com.thrikaal.repo.NotificationRepository;
import com.thrikaal.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

	private final NotificationRepository notificationRepository;
	private final NotificationLogRepository notificationLogRepository;
	private final UserServiceClient userServiceClient;
	private final NotificationRecipientRepository notificationRecipientRepository;

	@Transactional
	@Override
	public void createNotification(NotificationRequestDTO request, String createdBy) {

		validateTargetSelection(request);

		Notification notification = notificationRepository.save(Notification.builder().title(request.getTitle())
				.message(request.getMessage()).createdBy(createdBy).priority(request.getPriority()) // NORMAL / HIGH /
																									// URGENT
				.targetSelection(request.getTargetSelection()) // GLOBAL / STAFF / TARGET
				.active(true).createdAt(LocalDateTime.now()).targetEmployeeIds(request.getEmployeeIds()).build());

		List<UserDTO> users = resolveTargetUsers(request);

		for (UserDTO user : users) {

			notificationRecipientRepository.save(NotificationRecipient.builder().employeeId(user.getEmployeeId())
					.assignedAt(LocalDateTime.now()).notification(notification).build());

			notificationLogRepository.save(NotificationLog.builder().notificationId(notification.getId())
					.employeeId(user.getEmployeeId()).readStatus(false)
					.createdAt(LocalDateTime.now()).build());
		}
	}

	@Override
	public ResponseEntity<NotificationResponseDTO> getNotificationById(Long id) {

		Notification notification = notificationRepository.findById(id)
				.orElseThrow(() -> new RuntimeException("Notification not found"));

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
		notification.setTargetEmployeeIds(request.getEmployeeIds());
		notification.setCreatedBy(updatedBy);

		notificationRepository.save(notification);
		notificationRecipientRepository.save(NotificationRecipient.builder().notification(notification).build());

		log.info("Notification updated | id={}", notificationId);

		notificationLogRepository.deleteByNotificationId(notificationId);
		notificationRecipientRepository.deleteByNotificationId(notificationId);
		log.debug("Old notification logs deleted | notificationId={}", notificationId);

		List<UserDTO> users = resolveTargetUsers(request);

		List<NotificationRecipient> recipients = users
				.stream().map(user -> NotificationRecipient.builder().notification(notification)
						.employeeId(user.getEmployeeId()).viewed(false).assignedAt(LocalDateTime.now()).build())
				.toList();

		notificationRecipientRepository.saveAll(recipients);

		List<UserDTO> targetUsers = resolveTargetUsers(request);

		targetUsers
				.forEach(user -> notificationLogRepository.save(NotificationLog.builder().notificationId(notificationId)
						.employeeId(user.getEmployeeId()).readStatus(false).createdAt(LocalDateTime.now()).build()));

		log.info("New notification logs created | notificationId={}, userCount={}", notificationId, users.size());

		return ResponseEntity.ok("Notification updated successfully");
	}

	@Transactional
	@Override
	public ResponseEntity<String> deleteNotification(Long notificationId) {

		log.warn("Deleting notification | id={}", notificationId);

		Notification notification = notificationRepository.findById(notificationId).orElseThrow(() -> {
			log.warn("Notification not found for delete | id={}", notificationId);
			return new NotificationNotFoundException("Notification not found: " + notificationId);
		});

		notificationLogRepository.deleteByNotificationId(notificationId);
		notificationRecipientRepository.deleteByNotificationId(notificationId);
		notificationRepository.delete(notification);

		log.info("Notification deleted | id={}", notificationId);

		return ResponseEntity.ok("Notification deleted successfully");
	}

	@Override
	public ResponseEntity<List<NotificationUserStatusDTO>> getNotificationUserStatus(Long notificationId) {

		log.debug("Fetching notification user status | id={}", notificationId);

		List<NotificationLog> logs = notificationLogRepository.findByNotificationId(notificationId);

		List<NotificationUserStatusDTO> response = logs.stream().map(log -> {
			NotificationUserStatusDTO dto = new NotificationUserStatusDTO();
			dto.setEmployeeId(log.getEmployeeId());
			dto.setReadStatus(log.isReadStatus());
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

		long employeeCount = notificationLogRepository.countByNotificationId(notification.getId());

		dto.setEmployeeCount(employeeCount);

		return dto;
	}

	private void validateTargetSelection(NotificationRequestDTO request) {

		if (request.getTargetSelection() == TargetSelection.TARGET) {

			if (request.getEmployeeIds() == null || request.getEmployeeIds().isEmpty()) {
				throw new InvalidNotificationTargetException(
						"Employee IDs are required when target selection is TARGET");
			}
		}
	}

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

		default:
			log.error("Invalid target selection: {}", request.getTargetSelection());
			throw new InvalidNotificationTargetException("Invalid target selection");
		}
	}

	@Override
	public List<NotificationResponseDTO> getMyNotifications(String employeeId) {
		List<NotificationRecipient> assigned = notificationRecipientRepository.findByEmployeeId(employeeId);

		List<NotificationResponseDTO> responseList = new ArrayList<>();

		for (NotificationRecipient recipient : assigned) {

			Notification event = recipient.getNotification();

			responseList.add(mapToResponse(event));
		}

		return responseList.reversed();
	}



	@Override
	@Transactional
	public void createNotificationForServices(NotificationDto dto) {
		
		
	    Notification notification = Notification.builder()
	            .title(dto.getTitle())
	            .message(dto.getMessage())
	            .createdBy(dto.getCreatedBy())
	            .createdAt(LocalDateTime.now())
	            .active(true)
	            .build();

	   
	    Notification savedNotification = notificationRepository.save(notification);

	    
	    NotificationRecipient recipient = NotificationRecipient.builder()
	            .employeeId(dto.getEmployeeId())
	            .notification(savedNotification)
	            .viewed(false)
	            .assignedAt(LocalDateTime.now())
	            .build();

	   
	    notificationRecipientRepository.save(recipient);
	}

	
	@Override
	public void createNotificationForTeamServices(NotificationTeamDto dto) {
		// TODO Auto-generated method stub
		
		 Notification notification = Notification.builder()
		            .title(dto.getTitle())
		            .message(dto.getMessage())
		            .createdBy(dto.getCreatedBy())
		            .createdAt(LocalDateTime.now())
		            .active(true)
		            .build();

		   
		   Notification savedNotification = notificationRepository.save(notification);

		    // 2️⃣ Create recipients for ALL employees
		    Set<NotificationRecipient> recipients = new HashSet<>();

		    for (String employeeId : dto.getEmployeeIds()) {

		        NotificationRecipient recipient = NotificationRecipient.builder()
		                .employeeId(employeeId)
		                .notification(savedNotification)
		                .viewed(false)
		                .assignedAt(LocalDateTime.now())
		                .build();

		        recipients.add(recipient);
		    }

		    // 3️⃣ Save all recipients in batch
		    notificationRecipientRepository.saveAll(recipients);
		
	}

}
