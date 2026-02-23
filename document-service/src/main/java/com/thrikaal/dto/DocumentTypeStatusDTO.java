package com.thrikaal.dto;

import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
import lombok.*;

@Data
@AllArgsConstructor
@Builder
public class DocumentTypeStatusDTO {
	private DocumentType documentType;
	private DocumentStatus status;
}