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
    private String createdByRole;
	private String createdByName;
	private String userType;
    private List<AttendanceResponseDTO> attendance;
}
