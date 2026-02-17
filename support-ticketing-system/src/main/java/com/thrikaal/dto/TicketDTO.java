package com.thrikaal.dto;

import java.util.List;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TicketDTO {
	private String ticketId;
	private String category;
	private String type;
	private String subject;
	private String issueDetails;
	private String priority;
	private String employeeId;

	private List<AttachmentDTO> attachments;
}