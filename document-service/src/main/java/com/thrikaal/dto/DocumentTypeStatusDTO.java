package com.thrikaal.dto;

import com.thrikaal.enums.DocumentStatus;
import com.thrikaal.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class DocumentTypeStatusDTO {

    private DocumentType documentType;
    private DocumentStatus status;
}
