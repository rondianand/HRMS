package com.thrikaal.dto;

import java.time.LocalDateTime;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RecordDTO {
	private String ticketId;
	private String subject;
	private String category;
	private String type;
	private String status;
	private LocalDateTime creationDate;
	private String priority;
}