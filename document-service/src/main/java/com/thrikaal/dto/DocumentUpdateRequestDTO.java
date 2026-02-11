package com.thrikaal.dto;

import com.thrikaal.enums.DocumentType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class DocumentUpdateRequestDTO {

    @NotNull
    private String employeeId;   // optional – see security note below

    private DocumentType documentType;
}
