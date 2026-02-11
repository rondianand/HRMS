package com.thrikaal.repo;

import com.thrikaal.entity.EventEmployee;

import feign.Param;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventEmployeeRepository extends JpaRepository<EventEmployee,Long> {
    void deleteByEventId(Long eventId);

    List<EventEmployee> findByEventId(Long id);

    @Query("select e.employeeId from EventEmployee e where e.eventId = :eventId")
    List<String> findEmployeeIdsByEventId(Long eventId);

    @Query("select distinct e.department from EventEmployee e where e.eventId = :eventId")
    List<String> findDepartmentsByEventId(Long eventId);
    // 1️⃣ Check if employee exists
    boolean existsByEmployeeId(String employeeId);

    // 2️⃣ Fetch eventIds list
    @Query("SELECT ee.eventId FROM EventEmployee ee WHERE ee.employeeId = :employeeId")
    List<Long> findEventIdByEmployeeId(@Param("employeeId") String employeeId);
    
   

}
