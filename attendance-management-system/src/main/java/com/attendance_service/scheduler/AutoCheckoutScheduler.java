package com.attendance_service.scheduler;

import com.attendance_service.Entity.Attendance;
import com.attendance_service.Repository.AttendanceRepository;
import com.attendance_service.ServiceImpl.AttendanceServiceImpl;
import com.attendance_service.DepartTimings.DepartmentShiftService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class AutoCheckoutScheduler {

    private final AttendanceServiceImpl attendanceService;
    private final AttendanceRepository repository;
    private final DepartmentShiftService departmentShiftService;

    /**
     * Runs every 1 minute
     */
    @Scheduled(cron = "0 */1 * * * *")
    public void autoCheckoutEmployees() {
        log.info("==============================================");
        log.info("[SCHEDULER] Auto Checkout Scheduler Started");
        log.info("==============================================");

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        log.info("[SCHEDULER] Current Date: {}", today);
        log.info("[SCHEDULER] Current Time: {}", now);

        // Fetch all attendance records with timeOut = NULL
        List<Attendance> openAttendance = repository.findByTimeOutIsNull();
        log.info("[SCHEDULER] Total open attendance records found = {}", openAttendance.size());

        for (Attendance attendance : openAttendance) {
            try {
                String empId = attendance.getEmployeeId();
                String department = attendance.getDepartment();
                LocalDate recordDate = attendance.getDate();

                log.info("--------------------------------------------------");
                log.info("[SCHEDULER] Processing employee {}", empId);

                // Only process today's records
                if (!recordDate.equals(today)) {
                    log.info("[SCHEDULER] Skipping employee {} because record date {} is not today", empId, recordDate);
                    continue;
                }

                log.info("[SCHEDULER] Department for employee {} = {}", empId, department);

                // Get department shift details
                DepartmentShiftService.DepartmentShift shift = departmentShiftService.getShift(department);
                LocalDateTime shiftEndTime = LocalDateTime.of(today, shift.getEndTime());
                log.info("[SCHEDULER] Shift End Time for {} = {}", empId, shiftEndTime);

                // Skip if shift not ended
                if (now.isBefore(shiftEndTime)) {
                    log.info("[SCHEDULER] Shift not ended for employee {}. Skipping.", empId);
                    continue;
                }

                log.info("[SCHEDULER] Auto checkout triggered for employee {}", empId);

                // Call your existing service — does the actual checkout, calculation, audit
                attendanceService.checkOut(empId, true);

                log.info("[SCHEDULER] Auto checkout completed for employee {}", empId);

            } catch (Exception e) {
                // Log and continue with next employee — ensures 2nd, 3rd etc. are not skipped
                log.error("[SCHEDULER] Auto checkout failed for employee {}: {}", attendance.getEmployeeId(), e.getMessage(), e);
            }
        }

        log.info("==============================================");
        log.info("[SCHEDULER] Auto Checkout Scheduler Completed");
        log.info("==============================================");
    }
}