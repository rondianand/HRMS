package com.thrikaal.dto;

import lombok.*;

import java.util.List;

@Data
@AllArgsConstructor
@Builder
public class DocumentStatusResponseDTO {
	private String employeeId;
	private long totalDocuments;
	private List<DocumentTypeStatusDTO> documents;
}