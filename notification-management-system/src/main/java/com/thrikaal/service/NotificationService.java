package com.thrikaal.service;

import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.NotificationRequestDTO;
import com.thrikaal.dto.NotificationResponseDTO;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.NotificationUserStatusDTO;
import com.thrikaal.enums.DocumentType;

import org.springframework.http.ResponseEntity;

import java.util.List;

public interface NotificationService {
	void createNotification(NotificationRequestDTO request, String employeeId);

	ResponseEntity<NotificationResponseDTO> getNotificationById(Long id);

	List<NotificationResponseDTO> getAllNotifications();

	ResponseEntity<String> updateNotification(Long id, NotificationRequestDTO request, String employeeId);

	ResponseEntity<String> deleteNotification(Long id);

	ResponseEntity<List<NotificationUserStatusDTO>> getNotificationUserStatus(Long id);

	List<NotificationResponseDTO> getMyNotifications(String employeeId);

	

	void createNotificationForServices(NotificationDto dto);

	void createNotificationForTeamServices(NotificationTeamDto dto);
	
}
