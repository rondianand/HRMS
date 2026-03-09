package com.thrikaal.service;

import com.thrikaal.dto.LeaveAnalyticsResponse;
import com.thrikaal.entity.LeaveRequest;
import com.thrikaal.repo.LeaveRequestRepository;
import com.thrikaal.repo.MonthlyWorkingDayRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveAnalyticsServiceImpl implements LeaveAnalyticsService {

	private final LeaveRequestRepository leaveRepo;
    private final MonthlyWorkingDayRepository monthlyRepo;

    @Override
    public LeaveAnalyticsResponse getMonthly(String employeeId, int year, int month) {
        return calculate(employeeId, year, month, 1);
    }

    @Override
    public LeaveAnalyticsResponse getQuarterly(String employeeId, int year, int quarter) {

        int startMonth = (quarter - 1) * 3 + 1;
        return calculate(employeeId, year, startMonth, 3);
    }

    @Override
    public LeaveAnalyticsResponse getYearly(String employeeId, int year) {
        return calculate(employeeId, year, 1, 12);
    }

    private LeaveAnalyticsResponse calculate(String employeeId,
                                             int year,
                                             int startMonth,
                                             int months) {

        LocalDate startDate = LocalDate.of(year, startMonth, 1);
        LocalDate endDate = startDate.plusMonths(months).minusDays(1);

        int endMonth = startMonth + months - 1;

        long workingDays =
                monthlyRepo.sumWorkingDays(year, startMonth, endMonth);

        List<LeaveRequest> leaves =
                leaveRepo.findByEmployeeIdAndStartDateBetween(
                        employeeId,
                        startDate,
                        endDate
                );

        long leaveDays = 0;

        for (LeaveRequest leave : leaves) {

            LocalDate leaveStart =
                    leave.getStartDate().isBefore(startDate) ? startDate : leave.getStartDate();

            LocalDate leaveEnd =
                    leave.getEndDate().isAfter(endDate) ? endDate : leave.getEndDate();

            leaveDays += leaveStart.datesUntil(leaveEnd.plusDays(1)).count();
        }

        double leavePercentage =
                workingDays == 0 ? 0 : (leaveDays * 100.0) / workingDays;

        double workingPercentage = 100 - leavePercentage;

        return LeaveAnalyticsResponse.builder()
                .workingDays(workingDays)
                .leavesTaken(leaveDays)
                .leavePercentage(round(leavePercentage))
                .workingPercentage(round(workingPercentage))
                .build();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}