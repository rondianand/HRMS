package com.thrikaal.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.Set;
import java.util.UUID;

@Getter
@Builder
public class TeamResponseDTO {

    private UUID teamId;
    private String name;
    private Set<String> employeeIds;
}

