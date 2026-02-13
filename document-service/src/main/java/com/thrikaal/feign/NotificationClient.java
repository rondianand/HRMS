package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

import com.thrikaal.config.FeignAuthInterceptor;

import com.thrikaal.dto.NotificationDto;



@FeignClient(name = "notification-service",configuration = FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);
}
