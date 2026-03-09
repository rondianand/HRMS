package com.thrikaal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.MonthlyWorkingDays;

public interface MonthlyWorkingDayRepository 
        extends JpaRepository<MonthlyWorkingDays, Long> {

	Optional<MonthlyWorkingDays> findByYearAndMonth(int year, int month);

    List<MonthlyWorkingDays> findByYearAndMonthBetween(int year, int startMonth, int endMonth);

    @Query("SELECT COALESCE(SUM(m.workingDays),0) FROM MonthlyWorkingDays m WHERE m.year=:year AND m.month BETWEEN :startMonth AND :endMonth")
    long sumWorkingDays(int year, int startMonth, int endMonth);
    
    
}