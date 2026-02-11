package com.thrikaal.controller;

import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;
import com.thrikaal.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @PostMapping
    public TeamResponseDTO createTeam(@Valid @RequestBody TeamRequestDTO request) {
        return teamService.createTeam(request);
    }

    @PutMapping("/{teamId}")
    public TeamResponseDTO updateTeam(
            @PathVariable UUID teamId,
            @Valid @RequestBody TeamRequestDTO request
    ) {
        return teamService.updateTeam(teamId, request);
    }

    @GetMapping
    public List<TeamResponseDTO> getTeamsList() {
        return teamService.getTeamsList();
    }
    
    
    @GetMapping("/{teamId}")
    public TeamResponseDTO getTeamById(@PathVariable UUID teamId) {
        return teamService.getTeamById(teamId);
    }


    @DeleteMapping("/{teamId}")
    public void deleteTeam(@PathVariable UUID teamId) {
        teamService.deleteTeamById(teamId);
    }
}
