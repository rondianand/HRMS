package com.thrikaal.repo;

import com.thrikaal.entity.Task;
import com.thrikaal.enums.AssigneeType;
import com.thrikaal.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {
	List<Task> findByActiveTrueOrderByCreatedAtDesc();

	List<Task> findByStatusAndActiveTrueOrderByCreatedAtDesc(TaskStatus status);

	List<Task> findByAssigneeType(AssigneeType type);

	List<Task> findByActiveTrueAndSlaDueAtLessThanEqualAndStatusNot(
	        OffsetDateTime time,
	        TaskStatus status
	);
}