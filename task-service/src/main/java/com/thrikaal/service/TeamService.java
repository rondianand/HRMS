package com.thrikaal.service;

import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TeamService {

    TeamResponseDTO createTeam(TeamRequestDTO request);
    TeamResponseDTO updateTeam(UUID teamId, TeamRequestDTO request);
    List<TeamResponseDTO> getTeamsList();
    void deleteTeamById(UUID teamId);
	TeamResponseDTO getTeamById(UUID teamId);
}
