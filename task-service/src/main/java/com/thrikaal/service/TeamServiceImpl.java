package com.thrikaal.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;


import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;
import com.thrikaal.entity.Team;
import com.thrikaal.repo.TeamRepository;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
   

    @Override
    public TeamResponseDTO createTeam(TeamRequestDTO request) {

        Team team = Team.builder()
                .name(request.getName())
                .employeeIds(request.getEmployeeIds())
                .active(true)
                .build();

        teamRepository.save(team);
        return map(team);
    }

    @Override
    public TeamResponseDTO updateTeam(UUID teamId, TeamRequestDTO request) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));


        team.setName(request.getName());
        team.setEmployeeIds(request.getEmployeeIds());

        teamRepository.save(team);
        return map(team);
    }

    @Transactional(readOnly = true)
    @Override
    public List<TeamResponseDTO> getTeamsList() {
		
		 return teamRepository.findAll() .stream() .map(this::map) .toList();
		
  
    }
    
    @Override
    public TeamResponseDTO getTeamById(UUID teamId) {

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));

        return map(team);
    }

    @Override
    public void deleteTeamById(UUID teamId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));
        team.setActive(false);
        teamRepository.delete(team);
    }

    private TeamResponseDTO map(Team team) {
        return TeamResponseDTO.builder()
                .teamId(team.getTeamId())
                .name(team.getName())
                .employeeIds(team.getEmployeeIds())
                .build();
    }
}
