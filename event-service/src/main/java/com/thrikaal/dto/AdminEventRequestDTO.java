package com.thrikaal.dto;

import com.thrikaal.enums.EventCategory;
import com.thrikaal.enums.EventPriority;
import com.thrikaal.enums.EventTargetType;
import com.thrikaal.enums.MeetingType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Getter
@Setter
public class AdminEventRequestDTO {

    // =====================
    // BASIC INFO
    // =====================

    @NotBlank(message = "Title is mandatory")
    @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
    private String title;

    @NotBlank(message = "Description is mandatory")
    @Size(min = 5, max = 1000, message = "Description must be between 5 and 1000 characters")
    private String description;

    // =====================
    // DATE & TIME
    // =====================

    @NotNull(message = "Start date is required")
    @FutureOrPresent(message = "Start date cannot be in the past")
    private LocalDate startDate;

    @NotNull(message = "Start time is required")
    private LocalTime startTime;

    @NotNull(message = "End date is required")
    @FutureOrPresent(message = "End date cannot be in the past")
    private LocalDate endDate;

    @NotNull(message = "End time is required")
    private LocalTime endTime;

    // =====================
    // CLASSIFICATION
    // =====================

    @NotNull(message = "Priority is required")
    private EventPriority priority;

    @NotNull(message = "Category is required")
    private EventCategory category;

    @NotNull(message = "Target type is required")
    private EventTargetType targetType;

    // =====================
    // TARGETING
    // =====================

    // Required when targetType = SELECTED
    @Size(min = 1, message = "At least one employee must be selected")
    private List<
            @NotBlank(message = "Employee ID cannot be blank")
                    String
            > employeeIds;

    // Required when targetType = DEPARTMENT
    @Size(min = 1, message = "At least one department must be selected")
    private List<
            @NotBlank(message = "Department name cannot be blank")
                    String
            > departments;

    // =====================
    // MEETING
    // =====================

    @NotNull(message = "Meeting type is required")
    private MeetingType meetingType;

    @Size(max = 500, message = "Meeting link must not exceed 500 characters")
    private String meetingLink;
}
