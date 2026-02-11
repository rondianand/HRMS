package com.thrikaal.repo;

import com.thrikaal.entity.Task;
import com.thrikaal.entity.Team;
import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {
List<Task> findByActiveTrueOrderByCreatedAtDesc(); List<Task>
findByStatusAndActiveTrueOrderByCreatedAtDesc(TaskStatus status);
List<Task> findByAssigneeEmployeeId(String assigneeEmployeeId);


}
