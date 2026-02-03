package com.thrikaal.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
class AttachmentDTO {
    private String fileName;
    private String filePath;
    private String fileType;
}
