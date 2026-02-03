package com.thrikaal.service.impl;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.thrikaal.dto.NotificationDTO;
import com.thrikaal.entity.Notification;
import com.thrikaal.repository.NotificationRepository;

@Service
//@RequiredArgsConstructor
public class NotificationServiceImpl {

	@Autowired
	private NotificationRepository notificationRepository;

	// Method to generate and save the notification
	public NotificationDTO saveNotification(String employeeId, String message) {
		Notification notification = new Notification(employeeId, message, LocalDateTime.now());
		notificationRepository.save(notification);

		NotificationDTO notificationDTO = new NotificationDTO();
		notificationDTO.setEmployeeId(employeeId);
		notificationDTO.setMessage(message);
		notificationDTO.setTimestamp(notification.getTimestamp());

		return notificationDTO;
	}
}
