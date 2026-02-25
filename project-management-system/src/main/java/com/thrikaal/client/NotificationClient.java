package com.thrikaal.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;


import com.thrikaal.dto.NotificationDto;

@FeignClient(name = "notification-service", configuration = com.thrikaal.config.FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);
}