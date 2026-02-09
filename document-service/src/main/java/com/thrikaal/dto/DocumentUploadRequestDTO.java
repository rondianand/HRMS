package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DocumentUploadRequestDTO {

    @NotNull
    private String employeeId;

    @NotNull
    private DocumentType documentType;
}
