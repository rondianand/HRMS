package com.thrikaal.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
class AttachmentDTO {
	private String fileName;
	private String filePath;
	private String fileType;
}