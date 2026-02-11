package com.thrikaal.service;

import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.EventResponseDTO;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface EventService {
    ResponseEntity<String> createEvent(AdminEventRequestDTO request, String createdBy);

    List<EventResponseDTO> getEvents();

    ResponseEntity<EventResponseDTO> getEventById(Long eventId);

    ResponseEntity<String> updateEvent(Long eventId, AdminEventRequestDTO request, String employeeId);

    ResponseEntity<String> deleteEvent(Long eventId);
}
