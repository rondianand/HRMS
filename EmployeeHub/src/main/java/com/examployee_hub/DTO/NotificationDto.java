package com.examployee_hub.DTO;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationDto {
	private String employeeId;
	private String createdBy;
	private String message;
	private String title;
}