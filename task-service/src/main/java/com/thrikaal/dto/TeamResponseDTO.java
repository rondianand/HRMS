package com.thrikaal.dto;

import lombok.*;

import java.util.Set;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TeamResponseDTO {
	private UUID teamId;
	private String name;
	private Set<String> employeeIds;
}