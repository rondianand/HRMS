package com.thrikaal.entity;

import com.thrikaal.enums.*;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Entity
@Table(name = "events")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Event {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String title;

	private String createdBy;

	@Column(length = 2000)
	private String description;

	private LocalDate startDate;
	private LocalTime startTime;

	private LocalDate endDate;
	private LocalTime endTime;

	@Enumerated(EnumType.STRING)
	private EventPriority priority;

	@Enumerated(EnumType.STRING)
	private EventCategory category;

	@Enumerated(EnumType.STRING)
	private EventTargetType targetType;

	@Enumerated(EnumType.STRING)
	private EventStatus status;

	@Enumerated(EnumType.STRING)
	private MeetingType meetingType;

	private String meetingLink;

	private LocalDateTime createdAt;
	
	
	@OneToMany(mappedBy = "event", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<EventRecipient> recipients;
}