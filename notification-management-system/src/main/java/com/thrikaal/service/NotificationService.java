package com.thrikaal.service;

import com.thrikaal.dto.*;
import com.thrikaal.enums.NotificationStatus;

import org.springframework.http.ResponseEntity;

import java.util.List;

public interface NotificationService {
	void createNotification(NotificationRequestDTO request, String employeeId);

	ResponseEntity<NotificationResponseDTO> getNotificationById(Long id);

	List<NotificationResponseDTO> getAllNotifications();

	ResponseEntity<String> updateNotification(Long id, NotificationRequestDTO request, String employeeId);

	ResponseEntity<String> deleteNotification(Long id);

	ResponseEntity<List<NotificationUserStatusDTO>> getNotificationUserStatus(Long id);

	List<NotificationResponseDTO> getMyNotifications(String employeeId, NotificationStatus status);

	void createNotificationForServices(NotificationDto dto);

	void createNotificationForTeamServices(NotificationTeamDto dto);

	void markAllAsRead(String employeeId);

	void markAsRead(String employeeId, Long notificationId);
}