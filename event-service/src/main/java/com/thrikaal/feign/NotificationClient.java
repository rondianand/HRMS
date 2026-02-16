package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.securityconfig.FeignAuthInterceptor;

@FeignClient(name = "notification-service",configuration = FeignAuthInterceptor.class)
public interface NotificationClient {

	@PostMapping("/api/notifications/service/team")
	void createNotificationForTeamServices(NotificationTeamDto dto);
}
