package com.thrikaal.service;

import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TeamService {

    TeamResponseDTO createTeam(TeamRequestDTO request, String createdBy);
    TeamResponseDTO updateTeam(UUID teamId, TeamRequestDTO request, String createdBy);
    List<TeamResponseDTO> getTeamsList();
    void deleteTeamById(UUID teamId, String createdBy);
	TeamResponseDTO getTeamById(UUID teamId);
	List<TeamResponseDTO> getMyTeams(String employeeId);
}
