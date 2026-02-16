package com.thrikaal.repo;
import com.thrikaal.entity.Team;

import feign.Param;
import jakarta.validation.constraints.NotBlank;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.Team;

import feign.Param;

public interface TeamRepository extends JpaRepository<Team, UUID> {

	@Query("SELECT t FROM Team t JOIN t.employeeIds e WHERE e = :employeeId AND t.active = true")
	List<Team> findByEmployeeId(@Param("employeeId") String employeeId);
	 
}
