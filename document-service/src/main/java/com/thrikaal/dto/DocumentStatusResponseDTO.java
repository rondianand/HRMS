package com.thrikaal.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class DocumentStatusResponseDTO {

    private String employeeId;
    private long totalDocuments;
    private List<DocumentTypeStatusDTO> documents;
}
