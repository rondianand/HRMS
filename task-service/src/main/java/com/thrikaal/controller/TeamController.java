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

/**
 * REST Controller responsible for managing Team operations.
 *
 * This controller provides endpoints for: - Creating teams - Updating team
 * details - Fetching team information - Deleting teams - Retrieving teams
 * associated with an employee
 *
 * All sensitive operations require authenticated user validation.
 *
 * Base URL: /api/teams
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@Slf4j
public class TeamController {

	private final TeamService teamService;

	/**
	 * Creates a new team.
	 *
	 * Business Flow: - Validates request payload - Ensures authenticated user -
	 * Delegates creation logic to service layer
	 *
	 * @param request Team creation request payload
	 * @param user    Authenticated user
	 * @return Created TeamResponseDTO
	 */
	@PostMapping("/create")
	public TeamResponseDTO createTeam(@Valid @RequestBody TeamRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);
		return teamService.createTeam(request, user.getEmployeeId());
	}

	/**
	 * Updates an existing team.
	 *
	 * @param teamId  Team identifier
	 * @param request Updated team details
	 * @param user    Authenticated user
	 * @return Updated TeamResponseDTO
	 */
	@PutMapping("/update/{teamId}")
	public TeamResponseDTO updateTeam(@PathVariable Long teamId, @Valid @RequestBody TeamRequestDTO request,
			@AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);
		return teamService.updateTeam(teamId, request, user.getEmployeeId());
	}

	/**
	 * Retrieves list of all teams in the system.
	 *
	 * @return List of TeamResponseDTO
	 */
	@GetMapping("/getTeams")
	public List<TeamResponseDTO> getTeamsList() {
		return teamService.getTeamsList();
	}

	/**
	 * Retrieves a specific team by its ID.
	 *
	 * @param teamId Team identifier
	 * @return TeamResponseDTO
	 */
	@GetMapping("/get/{teamId}")
	public TeamResponseDTO getTeamById(@PathVariable Long teamId) {
		return teamService.getTeamById(teamId);
	}

	/**
	 * Deletes a team by its ID.
	 *
	 * Business Rule: - Only authenticated users can delete a team.
	 *
	 * @param teamId Team identifier
	 * @param user   Authenticated user
	 */
	@DeleteMapping("/delete/{teamId}")
	public void deleteTeam(@PathVariable Long teamId, @AuthenticationPrincipal CurrentUser user) {
		validateAuth(user);
		teamService.deleteTeamById(teamId, user.getEmployeeId());
	}

	/**
	 * Retrieves teams associated with the currently authenticated employee.
	 *
	 * @param user Authenticated user
	 * @return List of TeamResponseDTO
	 */
	@GetMapping("/myteams")
	public List<TeamResponseDTO> getMyTeams(@AuthenticationPrincipal CurrentUser user) {
		return teamService.getMyTeams(user.getEmployeeId());
	}

	/**
	 * Validates authentication of the current user.
	 *
	 * @param user Current authenticated user
	 * @throws UnauthorizedException if authentication details are missing
	 */
	private void validateAuth(CurrentUser user) {
		if (user == null || user.getEmployeeId() == null) {
			log.error("Unauthorized access attempt");
			throw new UnauthorizedException("Authentication required");
		}
	}
}