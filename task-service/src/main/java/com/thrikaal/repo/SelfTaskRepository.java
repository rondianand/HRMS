package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.SelfTask;


import java.util.Optional;
import java.util.UUID;

public interface SelfTaskRepository extends JpaRepository<SelfTask, UUID>{

	Optional<SelfTask> findByActiveTrueOrderByCreatedAtDesc();

}
