package com.thrikaal.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thrikaal.entity.SelfTask;

import java.util.Optional;


public interface SelfTaskRepository extends JpaRepository<SelfTask, Long> {

	Optional<SelfTask> findByActiveTrueOrderByCreatedAtDesc();
}