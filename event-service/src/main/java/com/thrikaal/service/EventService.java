package com.thrikaal.service;

import com.thrikaal.dto.*;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface EventService {
	void createEvent(AdminEventRequestDTO request, String createdBy);

	List<EventResponseDTO> getEvents();

	ResponseEntity<EventResponseDTO> getEventById(Long eventId);

	void updateEvent(Long eventId, AdminEventRequestDTO request, String employeeId);

	void deleteEvent(Long eventId, String createdBy);

	List<EmployeeNotificationResponseDTO> getNotificationsByEmployeeId(String employeeId);

	List<EventResponseDTO> getMyEvents(String employeeId);
}