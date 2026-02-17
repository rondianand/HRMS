package com.attendance_service.userclient;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import com.attendance_service.DTOs.NotificationDto;
import com.attendance_service.SecurityConfig.FeignAuthInterceptor;




@FeignClient(name = "notification-service",configuration = FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);

}