package com.thrikaal.controller;

import com.thrikaal.dto.NotificationDto;
import com.thrikaal.dto.NotificationRequestDTO;
import com.thrikaal.dto.NotificationResponseDTO;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.NotificationUserStatusDTO;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;


	@PostMapping("/create")
	public ResponseEntity<String> createNotification(@Valid @RequestBody NotificationRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Create notification requested by [{}]", user.getEmployeeId());

		notificationService.createNotification(request, user.getEmployeeId());

		log.info("Notification created successfully by [{}]", user.getEmployeeId());

		return ResponseEntity.ok("Notification created successfully");
	}

	@GetMapping("/get/{id}")
	public ResponseEntity<NotificationResponseDTO> getById(@PathVariable Long id,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.getNotificationById(id);
	}

	@GetMapping("/getAll")
	public ResponseEntity<List<NotificationResponseDTO>> getAll(@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch all notifications requested by [{}]", user.getEmployeeId());

		List<NotificationResponseDTO> list = notificationService.getAllNotifications();

		log.info("Fetched [{}] notifications for [{}]", list.size(), user.getEmployeeId());

		return ResponseEntity.ok(list);
	}

	@GetMapping("/getMyNotifications")
	public List<NotificationResponseDTO> getMyNotifications(@AuthenticationPrincipal CurrentUser user) {
		return notificationService.getMyNotifications(user.getEmployeeId());
	}

	@PutMapping("/update/{id}")
	public ResponseEntity<String> update(@PathVariable Long id, @Valid @RequestBody NotificationRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Update notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.updateNotification(id, request, user.getEmployeeId());
	}

	@DeleteMapping("/delete/{id}")
	public ResponseEntity<String> delete(@PathVariable Long id, @AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.warn("Delete notification [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.deleteNotification(id);
	}

	@GetMapping("/users/{id}")
	public ResponseEntity<List<NotificationUserStatusDTO>> userStatus(@PathVariable Long id,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);

		log.info("Fetch notification user status [{}] requested by [{}]", id, user.getEmployeeId());

		return notificationService.getNotificationUserStatus(id);
	}

	
	@PostMapping("/service")
	public void createNotificationForServices(@RequestBody NotificationDto dto) {
		notificationService.createNotificationForServices(dto);	
	}
	
	
	@PostMapping("/service/team")
	void createNotificationForTeamServices(@RequestBody NotificationTeamDto dto) {
		notificationService.createNotificationForTeamServices(dto);	
	}
	
	
	
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedException("Authentication required");
		}
	}
}
