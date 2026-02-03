package com.thrikaal.service;

import com.thrikaal.dto.NotificationDTO;

public interface NotificationService {

	NotificationDTO saveNotification(String employeeId, String message);

}
