package com.thrikaal.controller;

import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;
import com.thrikaal.exception.UnauthorizedException;
import com.thrikaal.securityconfig.CurrentUser;
import com.thrikaal.service.TeamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@Slf4j
public class TeamController {

	 private final TeamService teamService;

	    @PostMapping("/create")
	    public TeamResponseDTO createTeam(@Valid @RequestBody TeamRequestDTO request,@AuthenticationPrincipal CurrentUser user) {
	        validateAuth(user);
	    	return teamService.createTeam(request,user.getEmployeeId());
	    }

	    @PutMapping("/update/{teamId}")
	    public TeamResponseDTO updateTeam(
	            @PathVariable UUID teamId,
	            @Valid @RequestBody TeamRequestDTO request,
	            @AuthenticationPrincipal CurrentUser user
	    ) {
	    	  validateAuth(user);
	        return teamService.updateTeam(teamId, request,user.getEmployeeId());
	    }

	    @GetMapping("/getTeams")
	    public List<TeamResponseDTO> getTeamsList() {
	        return teamService.getTeamsList();
	    }
	    
	    
	    @GetMapping("/get/{teamId}")
	    public TeamResponseDTO getTeamById(@PathVariable UUID teamId) {
	        return teamService.getTeamById(teamId);
	    }


	    @DeleteMapping("/delete/{teamId}")
	    public void deleteTeam(@PathVariable UUID teamId,@AuthenticationPrincipal CurrentUser user) {
	    	  validateAuth(user);
	        teamService.deleteTeamById(teamId,user.getEmployeeId());
	    }
	    
	    
	    @GetMapping("/myteams")
	    public List<TeamResponseDTO> getMyTeams(@AuthenticationPrincipal CurrentUser user) {
	        return teamService.getMyTeams(user.getEmployeeId());
	    }
	    
	    private void validateAuth(CurrentUser user) {
	        if (user == null || user.getEmployeeId() == null) {
	            log.error("Unauthorized access attempt");
	            throw new UnauthorizedException("Authentication required");
	        }
	    }
}
