package com.thrikaal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.thrikaal.dto.NotificationDTO;

@FeignClient(name = "notification-service", url = "http://localhost:8089/api/notifications") // The URL of your
																								// notification service
public interface NotificationServiceFeignClient {

	@PostMapping("/send")
	NotificationDTO sendNotification(@RequestParam("employeeId") String employeeId,
			@RequestParam("message") String message);
}
