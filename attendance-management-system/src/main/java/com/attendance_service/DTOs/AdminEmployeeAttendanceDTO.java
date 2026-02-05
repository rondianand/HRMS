package com.attendance_service.DTOs;

import java.time.LocalDate;
import java.util.List;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminEmployeeAttendanceDTO {

    private String employeeId;
    private String username;
    private String department;
    private String profileImage;   // Base64
    private LocalDate dateOfJoining;
    private String email;
    private String phoneNumber;
    private List<AttendanceResponseDTO> attendance;
}
