package com.thrikaal.dto;

import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DocumentResponseDTO {
	private Long id;
	private String employeeId;
	private String fileName;
	private String fileType;
	private DocumentType documentType;
	private LocalDateTime uploadedAt;
	private DocumentStatus status;
	private boolean isVerified;
}