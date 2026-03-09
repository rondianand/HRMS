package com.user_service.Repo;

import com.user_service.Entity.Resignation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResignationRepository extends JpaRepository<Resignation, Long> {

    // ================= BASIC =================

    List<Resignation> findByEmployeeId(String employeeId);

    List<Resignation> findByStatus(String status);

    boolean existsByEmployeeIdAndStatus(String employeeId, String status);

    List<Resignation> findByEmployeeIdIn(List<String> employeeIds);

    List<Resignation> findByEmployeeIdInAndStatus(List<String> employeeIds, String status);

    List<Resignation> findByEmployeeIdInAndStatusIn(List<String> employeeIds, List<String> statuses);
}