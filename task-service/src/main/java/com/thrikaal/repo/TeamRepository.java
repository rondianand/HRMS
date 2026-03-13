package com.thrikaal.repo;

import com.thrikaal.entity.Team;
import feign.Param;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.*;

public interface TeamRepository extends JpaRepository<Team, Long> {
	@Query("SELECT t FROM Team t JOIN t.employeeIds e WHERE e = :employeeId AND t.active = true")
	List<Team> findByEmployeeId(@Param("employeeId") String employeeId);
}