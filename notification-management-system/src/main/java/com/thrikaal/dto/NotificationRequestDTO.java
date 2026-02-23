package com.thrikaal.dto;

import com.thrikaal.enums.NotificationPriority;
import com.thrikaal.enums.TargetSelection;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class NotificationRequestDTO {

	@NotBlank(message = "Title must not be blank")
	@Size(max = 150, message = "Title must not exceed 150 characters")
	private String title;

	@NotBlank(message = "Message must not be blank")
	@Size(max = 1000, message = "Message must not exceed 1000 characters")
	private String message;

	@NotNull(message = "Priority is required")
	private NotificationPriority priority; // NORMAL / HIGH / URGENT

	@NotNull(message = "Target selection is required")
	private TargetSelection targetSelection; // GLOBAL / TARGET

	private List<String> employeeIds;
}