package com.thrikaal.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.thrikaal.dto.NotificationDTO;
import com.thrikaal.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

	@Autowired
	private NotificationService notificationService;

	@PostMapping("/send")
	public NotificationDTO sendNotification(@RequestParam String employeeId, @RequestParam String message) {
		// Send notification and return response
		return notificationService.saveNotification(employeeId, message);
	}
}
