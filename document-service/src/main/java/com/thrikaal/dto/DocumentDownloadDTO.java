package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DocumentDownloadDTO {
    private String fileName;
    private String fileType;
    private byte[] fileData;
    private DocumentType documentType;
}
