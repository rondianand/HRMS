package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;


import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.NotificationTeamDto;

@FeignClient(name = "notification-service",configuration = com.thrikaal.securityconfig.FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service")
	void createNotificationForServices(NotificationDto dto);

	@PostMapping("/api/notifications/service/team")
	void createNotificationForTeamServices(NotificationTeamDto dto);
}
