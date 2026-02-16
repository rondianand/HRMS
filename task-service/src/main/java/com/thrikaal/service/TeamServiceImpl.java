package com.thrikaal.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.thrikaal.client.NotificationClient;
import com.thrikaal.dto.NotificationTeamDto;
import com.thrikaal.dto.TeamRequestDTO;
import com.thrikaal.dto.TeamResponseDTO;
import com.thrikaal.entity.Team;
import com.thrikaal.exception.TeamNotFoundException;
import com.thrikaal.repo.TeamRepository;

import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

	 private final TeamRepository teamRepository;
	    private final NotificationClient notificationClient;
	   

	    @Override
	    public TeamResponseDTO createTeam(TeamRequestDTO request,String createdBy) {

	        Team team = Team.builder()
	                .name(request.getName())
	                .employeeIds(request.getEmployeeIds())
	                .active(true)
	                .build();

	        teamRepository.save(team);
	        
	        String title="Team Created";
	 		String message="Team Created For Task Assignment";
	 		
	 		NotificationTeamDto dto=new NotificationTeamDto();
	 		dto.setCreatedBy(createdBy);
	 		dto.setEmployeeIds(request.getEmployeeIds());
	 		dto.setMessage(message);
	 		dto.setTitle(title);
	 		notificationClient.createNotificationForTeamServices(dto);
	        
	        return map(team);
	    }

	    @Override
	    public TeamResponseDTO updateTeam(UUID teamId, TeamRequestDTO request,String createdBy) {

	        Team team = teamRepository.findById(teamId)
	                .orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + teamId));


	        Set<String> oldEmployeeIds = new HashSet<>(team.getEmployeeIds());
	        Set<String> newEmployeeIds = new HashSet<>(request.getEmployeeIds());

	        // Find added employees
	        Set<String> addedEmployees = new HashSet<>(newEmployeeIds);
	        addedEmployees.removeAll(oldEmployeeIds);

	        // Find removed employees
	        Set<String> removedEmployees = new HashSet<>(oldEmployeeIds);
	        removedEmployees.removeAll(newEmployeeIds);

	        // Update team
	        team.setName(request.getName());
	        team.setEmployeeIds(newEmployeeIds);
	        teamRepository.save(team);

	        // Notify added employees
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

	    @Transactional(readOnly = true)
	    @Override
	    public List<TeamResponseDTO> getTeamsList() {
			
			 return teamRepository.findAll() .stream() .map(this::map) .toList();
			
	  
	    }
	    
	    @Override
	    @Transactional(readOnly = true)
	    public List<TeamResponseDTO> getMyTeams(String employeeId) {

	        return teamRepository.findByEmployeeId(employeeId)
	                .stream()
	                .map(this::map)
	                .toList();
	    }

	    
	    @Override
	    public TeamResponseDTO getTeamById(UUID teamId) {

	        Team team = teamRepository.findById(teamId)
	                .orElseThrow(() ->new TeamNotFoundException("Team not found with id: " + teamId));

	        return map(team);
	    }

	    @Override
	    public void deleteTeamById(UUID teamId,String createdBy) {
	        Team team = teamRepository.findById(teamId)
	                .orElseThrow(() -> new TeamNotFoundException("Team not found with id: " + teamId));
	        team.setActive(false);
	        
	     // 1️⃣ Get employees before deletion
	        Set<String> employeeIds = new HashSet<>(team.getEmployeeIds());

	        // 2️⃣ Send notification to all team members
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

	    private TeamResponseDTO map(Team team) {
	        return TeamResponseDTO.builder()
	                .teamId(team.getTeamId())
	                .name(team.getName())
	                .employeeIds(team.getEmployeeIds())
	                .build();
	    }
}
