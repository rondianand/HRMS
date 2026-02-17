package com.user_service.feignclient;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import com.user_service.DTO.NotificationDto;
import com.user_service.config.FeignAuthInterceptor;


@FeignClient(name = "notification-service",configuration = FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);

}