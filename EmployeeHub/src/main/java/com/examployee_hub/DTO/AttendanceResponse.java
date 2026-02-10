package com.examployee_hub.DTO;

import java.time.LocalDate;

import java.util.List;
 
import lombok.Data;
 
@Data

public class AttendanceResponse {


	  private String employeeId;

	    private String username;

	    private String department;

	    private byte[]  profileImage;

	    private LocalDate dateOfJoining;

	    private String email;

	    private String createdByRole;

		private String createdByName;

	    private String phoneNumber;

	    private String userType;

	    private List<AttendanceDetailDTO> attendance;

 
}

 