package com.thrikaal.service;

import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TeamService {
	TeamResponseDTO createTeam(TeamRequestDTO request, String createdBy);

	TeamResponseDTO updateTeam(Long teamId, TeamRequestDTO request, String string);

	List<TeamResponseDTO> getTeamsList();

	void deleteTeamById(Long teamId, String createdBy);

	TeamResponseDTO getTeamById(Long teamId);

	List<TeamResponseDTO> getMyTeams(String employeeId);
}