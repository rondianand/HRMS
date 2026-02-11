package com.thrikaal.controller;



import com.thrikaal.dto.AdminEventRequestDTO;
import com.thrikaal.dto.EmployeeNotificationResponseDTO;
import com.thrikaal.dto.EventResponseDTO;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
@Slf4j
public class AdminEventController {

    private final EventService eventService;
    

    @PreAuthorize("hasAnyRole('ADMIN')")
    @PostMapping
    public ResponseEntity<String> createEvent(
            @Valid @RequestBody AdminEventRequestDTO request,
            @AuthenticationPrincipal CurrentUser user
    ) {

        validateAuth(user);

        log.info("Create event request received by [{}]", user.getEmployeeId());

        eventService.createEvent(request, user.getEmployeeId());

        log.info("Event created successfully by [{}]", user.getEmployeeId());

        return ResponseEntity.ok("Event created & notifications sent");
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @GetMapping
    public ResponseEntity<List<EventResponseDTO>> getAllEvents(
            @AuthenticationPrincipal CurrentUser user
    ) {
        validateAuth(user);

        log.info("Fetching all events requested by [{}]", user.getEmployeeId());

        List<EventResponseDTO> list = eventService.getEvents();

        log.info("Fetched [{}] events for user [{}]", list.size(), user.getEmployeeId());

        return ResponseEntity.ok(list);
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @GetMapping("/{eventId}")
    public ResponseEntity<EventResponseDTO> getById(  @PathVariable Long eventId,
                                                      @AuthenticationPrincipal CurrentUser user) {
        validateAuth(user);

        log.info("Fetching event [{}] requested by [{}]", eventId, user.getEmployeeId());

        return eventService.getEventById(eventId);
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @PutMapping("/{eventId}")
    public ResponseEntity<String> update(
            @PathVariable Long eventId,
            @Valid @RequestBody AdminEventRequestDTO request,
            @AuthenticationPrincipal CurrentUser user
    ) {
        validateAuth(user);

        log.info("Update event [{}] requested by [{}]", eventId, user.getEmployeeId());
        eventService.updateEvent(eventId, request, user.getEmployeeId());

        return ResponseEntity.ok("Event Updated & notifications sent");
    }

    @PreAuthorize("hasAnyRole('ADMIN')")
    @DeleteMapping("/{eventId}")
    public ResponseEntity<String> delete(@PathVariable Long eventId,
                                         @AuthenticationPrincipal CurrentUser user) {
        validateAuth(user);

        log.warn("Delete event [{}] requested by [{}]", eventId, user.getEmployeeId());
        
        eventService.deleteEvent(eventId);

        return ResponseEntity.ok("Event Deleted & notifications sent");
    }
    
    
//    @GetMapping("/my")
//    public ResponseEntity<List<EventResponseDTO>> getMyEvents(
//            @AuthenticationPrincipal CurrentUser user) {
//
//        validateAuth(user);
//
//        log.info("Fetching events for employee [{}]", user.getEmployeeId());
//
//        List<EventResponseDTO> list =
//                eventService.getAllEventsByEmployeeId(user.getEmployeeId());
//
//        return ResponseEntity.ok(list);
//    }
//    
    
    
    @PreAuthorize("hasRole('EMPLOYEE')")
    @GetMapping("/my")
    public List<EmployeeNotificationResponseDTO> getMyNotifications(
            @AuthenticationPrincipal CurrentUser user) {

        log.info("Fetching notifications for employee {}", user.getEmployeeId());

        return eventService.getNotificationsByEmployeeId(
                user.getEmployeeId()
        );
    }
    


    // =====================================================
    // AUTH VALIDATION (COMMON)
    // =====================================================
    private void validateAuth(CurrentUser user) {
        if (user == null || user.getEmployeeId() == null) {
            log.error("Unauthorized access attempt");
            throw new UnauthorizedException("Authentication required");
        }
    }

}
