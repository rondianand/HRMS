package com.thrikaal.service;



import org.springframework.stereotype.Service;

import com.thrikaal.dto.WorkingDayRequestDTO;
import com.thrikaal.entity.MonthlyWorkingDays;
import com.thrikaal.repo.MonthlyWorkingDayRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class MonthlyWorkingDayService {

    private final MonthlyWorkingDayRepository repository;

    public MonthlyWorkingDays save(WorkingDayRequestDTO request) {

        log.info("Saving working days for year {} month {}", request.getYear(), request.getMonth());
        MonthlyWorkingDays days=new MonthlyWorkingDays();
        days.setHolidays(request.getHolidays());
        days.setMonth(request.getMonth());
        days.setTotalDays(request.getTotalDays());
        days.setWeekends(request.getWeekends());
        days.setWorkingDays(request.getWorkingDays());
        days.setYear(request.getYear());
        
        MonthlyWorkingDays updatedDays= repository.save(days);
        return updatedDays;
    }

	public int getWorkingDays(int year, int month) {
		 MonthlyWorkingDays data =
	                repository.findByYearAndMonth(year, month)
	                        .orElseThrow(() ->
	                                new RuntimeException("Working days not found for year "
	                                        + year + " and month " + month));

	        return data.getWorkingDays();
	}
}