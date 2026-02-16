package com.thrikaal.service;

import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.EmployeeNotificationResponseDTO;
import com.thrikaal.dto.EventResponseDTO;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface EventService {
    void createEvent(AdminEventRequestDTO request, String createdBy);

    List<EventResponseDTO> getEvents();

    ResponseEntity<EventResponseDTO> getEventById(Long eventId);

    void updateEvent(Long eventId, AdminEventRequestDTO request, String employeeId);

	void deleteEvent(Long eventId,String createdBy);

	//List<EventResponseDTO> getAllEventsByEmployeeId(String employeeId);
    
    List<EmployeeNotificationResponseDTO> getNotificationsByEmployeeId(String employeeId);
}
