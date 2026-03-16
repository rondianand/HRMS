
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

        log.info("[SCHEDULER] Auto checkout scheduler started");

        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        // Fetch employees who checked in but did NOT checkout
        List<Attendance> openAttendance =
                repository.findByDateAndTimeOutIsNull(today);

        log.info("[SCHEDULER] Found {} employees without checkout", openAttendance.size());

        for (Attendance attendance : openAttendance) {

            try {

                String empId = attendance.getEmployeeId();
                String department = attendance.getDepartment();

                log.info("[SCHEDULER] Checking employee {} department {}", empId, department);

                // Fetch department shift
                DepartmentShiftService.DepartmentShift shift =
                        departmentShiftService.getShift(department);

                LocalDateTime shiftEndTime =
                        LocalDateTime.of(today, shift.getEndTime());

                // Important: Only checkout AFTER shift end
                if (now.isBefore(shiftEndTime)) {

                    log.info("[SCHEDULER] Skipping employee {} because shift not ended. ShiftEnd={}",
                            empId, shiftEndTime);

                    continue;
                }

                log.info("[SCHEDULER] Auto checkout triggered for employee {}", empId);

                // Call service
                attendanceService.checkOut(empId, true);

            } catch (Exception e) {

                log.error("[SCHEDULER] Auto checkout failed for employee {}",
                        attendance.getEmployeeId(), e);
            }
        }

        log.info("[SCHEDULER] Auto checkout scheduler completed");
    }
}