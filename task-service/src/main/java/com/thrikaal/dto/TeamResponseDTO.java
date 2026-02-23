package com.thrikaal.dto;

import lombok.*;

import java.util.Set;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TeamResponseDTO {
	private Long teamId;
	private String name;
	private Set<String> employeeIds;
}