package com.thrikaal.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ProjectResponseDTO {
    
	private String projectCode;
    private String name;
    private String description;

    private Long clientId;
    private String status;

    private String priority;
    private LocalDate startDate;
    private LocalDate endDate;

    private Double budget;
    private String currency;

    private Long createdBy;
    private Long projectManagerId;

    private List<ProjectDocumentDTO> documents = new ArrayList<>();
}