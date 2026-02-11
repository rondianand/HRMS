package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import lombok.*;

import java.time.LocalDateTime;
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DocumentGetResponseDTO {

    private Long documentId;
    private String employeeId;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private DocumentType documentType;
    private String createdBy;
    private LocalDateTime uploadedAt;

    // ✅ BLOB as Base64
    private String fileDataBase64;
}
