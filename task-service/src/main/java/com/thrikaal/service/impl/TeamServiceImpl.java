package com.thrikaal.service.impl;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.dto.*;
import com.thrikaal.entity.Team;
import com.thrikaal.exception.TeamNotFoundException;
import com.thrikaal.repo.TeamRepository;
import com.thrikaal.service.TeamService;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

/**
 * Implementation of TeamService.
 *
 * Business Responsibilities: - Create and manage teams - Handle employee
 * membership changes - Trigger notifications for team-related actions - Provide
 * team retrieval APIs
 *
 * Architectural Notes: - Uses NotificationClient for inter-service
 * communication - Implements change-detection logic for membership updates -
 * Uses transactional boundaries for data consistency
 */
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {
	private final TeamRepository teamRepository;
	private final NotificationClient notificationClient;

	/**
	 * Creates a new team and notifies assigned employees.
	 *
	 * Business Flow: 1. Build Team entity from request 2. Persist team 3. Trigger
	 * notification for all assigned employees
	 *
	 * @param request   Team creation payload
	 * @param createdBy Employee ID of creator
	 * @return TeamResponseDTO
	 */
	@Override
	public TeamResponseDTO createTeam(TeamRequestDTO request, String createdBy) {

		Team team = Team.builder().name(request.getName()).employeeIds(request.getEmployeeIds()).active(true).build();

		teamRepository.save(team);

		// Notify employees about team creation
		NotificationTeamDto dto = new NotificationTeamDto();
		dto.setCreatedBy(createdBy);
		dto.setEmployeeIds(request.getEmployeeIds());
		dto.setTitle("Team Created");
		dto.setMessage("Team Created For Task Assignment");

		notificationClient.createNotificationForTeamServices(dto);

		return map(team);
	}

	/**
	 * Updates team details and detects membership changes.
	 *
	 * Business Logic: - Detect newly added employees - Detect removed employees -
	 * Send targeted notifications accordingly
	 *
	 * @param teamId    Team identifier
	 * @param request   Updated team data
	 * @param createdBy Employee performing update
	 * @return Updated TeamResponseDTO
	 */
	@Override
	public TeamResponseDTO updateTeam(Long teamId, TeamRequestDTO request, String createdBy) {
		Team team = teamRepository.findById(teamId)
				.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + teamId));

		Set<String> oldEmployeeIds = new HashSet<>(team.getEmployeeIds());
		Set<String> newEmployeeIds = new HashSet<>(request.getEmployeeIds());

		// Identify added employees
		Set<String> addedEmployees = new HashSet<>(newEmployeeIds);
		addedEmployees.removeAll(oldEmployeeIds);

		// Identify removed employees
		Set<String> removedEmployees = new HashSet<>(oldEmployeeIds);
		removedEmployees.removeAll(newEmployeeIds);

		// Update team entity
		team.setName(request.getName());
		team.setEmployeeIds(newEmployeeIds);
		teamRepository.save(team);

		// Notify newly added employees
		if (!addedEmployees.isEmpty()) {
			NotificationTeamDto addedDto = new NotificationTeamDto();
			addedDto.setCreatedBy(createdBy);
			addedDto.setEmployeeIds(addedEmployees);
			addedDto.setTitle("Added to Team");
			addedDto.setMessage("You have been added to team: " + team.getName());

			notificationClient.createNotificationForTeamServices(addedDto);
		}

		// Notify removed employees
		if (!removedEmployees.isEmpty()) {
			NotificationTeamDto removedDto = new NotificationTeamDto();
			removedDto.setCreatedBy(createdBy);
			removedDto.setEmployeeIds(removedEmployees);
			removedDto.setTitle("Removed from Team");
			removedDto.setMessage("You have been removed from team: " + team.getName());

			notificationClient.createNotificationForTeamServices(removedDto);
		}

		return map(team);
	}

	/**
	 * Retrieves all teams.
	 *
	 * Read-only transactional boundary for performance optimization.
	 *
	 * @return List of TeamResponseDTO
	 */
	@Transactional(readOnly = true)
	@Override
	public List<TeamResponseDTO> getTeamsList() {

		return teamRepository.findAll().stream().map(this::map).toList();
	}

	/**
	 * Retrieves teams associated with a specific employee.
	 *
	 * @param employeeId Employee identifier
	 * @return List of TeamResponseDTO
	 */
	@Override
	@Transactional(readOnly = true)
	public List<TeamResponseDTO> getMyTeams(String employeeId) {

		return teamRepository.findByEmployeeId(employeeId).stream().map(this::map).toList();
	}

	/**
	 * Retrieves team details by ID.
	 *
	 * @param teamId Team identifier
	 * @return TeamResponseDTO
	 */
	@Override
	public TeamResponseDTO getTeamById(Long teamId) {

		Team team = teamRepository.findById(teamId)
				.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + teamId));

		return map(team);
	}

	/**
	 * Deletes a team (soft delete logic applied before physical deletion).
	 *
	 * Business Flow: 1. Mark team as inactive 2. Notify all team members 3. Delete
	 * entity from database
	 *
	 * @param teamId    Team identifier
	 * @param createdBy Employee performing deletion
	 */
	@Override
	public void deleteTeamById(Long teamId, String createdBy) {
		Team team = teamRepository.findById(teamId)
				.orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + teamId));
		team.setActive(false);

		/** 1️) Get employees before deletion */
		Set<String> employeeIds = new HashSet<>(team.getEmployeeIds());

		/** 2️) Send notification to all team members */
		if (employeeIds != null && !employeeIds.isEmpty()) {

			NotificationTeamDto dto = new NotificationTeamDto();
			dto.setCreatedBy(createdBy);
			dto.setEmployeeIds(employeeIds);
			dto.setTitle("Team Deleted");
			dto.setMessage("Team '" + team.getName() + "' has been deleted.");

			notificationClient.createNotificationForTeamServices(dto);
		}

		teamRepository.delete(team);
	}

	/**
	 * Maps Team entity to TeamResponseDTO.
	 *
	 * @param team Team entity
	 * @return TeamResponseDTO
	 */
	private TeamResponseDTO map(Team team) {
		return TeamResponseDTO.builder().teamId(team.getTeamId()).name(team.getName())
				.employeeIds(team.getEmployeeIds()).build();
	}
}