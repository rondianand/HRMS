package com.examployee_hub.feignclients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import com.examployee_hub.DTO.NotificationDto;
import com.examployee_hub.securityconfig.FeignAuthInterceptor;

@FeignClient(name = "notification-service", configuration = FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);
}