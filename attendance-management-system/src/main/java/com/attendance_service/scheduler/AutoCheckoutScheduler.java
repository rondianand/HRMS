//package com.attendance_service.scheduler;
//
//import com.attendance_service.Entity.Attendance;
//import com.attendance_service.Repository.AttendanceRepository;
//import com.attendance_service.DepartTimings.DepartmentShiftService;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import java.time.*;
//import java.util.List;
//
//@Component
//@RequiredArgsConstructor
//@Slf4j
//public class AutoCheckoutScheduler {
//
//    private final AttendanceRepository repository;
//    private final DepartmentShiftService departmentShiftService;
//
//    @Scheduled(cron = "0 */5 * * * *") // every 5 minutes
//    public void autoCheckoutEmployees() {
//
//        LocalDate today = LocalDate.now();
//        LocalDateTime now = LocalDateTime.now();
//
//        log.info("Running AUTO CHECKOUT scheduler");
//
//        List<Attendance> records =
//                repository.findByDateAndTimeOutIsNull(today);
//        log.info("Auto checkout process started. Records found: {}", records.size());
//        for (Attendance attendance : records) {
//
//            String department = attendance.getDepartment();
//
//            DepartmentShiftService.DepartmentShift shift =
//                    departmentShiftService.getShift(department);
//
//            LocalDateTime shiftEnd =
//                    LocalDateTime.of(today, shift.getEndTime());
//
//            // if shift finished
//            if (now.isAfter(shiftEnd)) {
//
//                attendance.setTimeOut(shiftEnd);
//
//                Duration duration =
//                        Duration.between(attendance.getTimeIn(), shiftEnd);
//
//                long hours = duration.toHours();
//                long minutes = duration.minusHours(hours).toMinutes();
//                long seconds = duration.minusHours(hours).minusMinutes(minutes).getSeconds();
//
//                String totalHours =
//                        String.format("%02d:%02d:%02d", hours, minutes, seconds);
//
//                attendance.setTotalHours(totalHours);
//
//                repository.save(attendance);
//
//                log.info("AUTO CHECKOUT completed for employee {}",
//                        attendance.getEmployeeId());
//            }
//        }
//    }
//}

package com.attendance_service.scheduler;

import com.attendance_service.Entity.Attendance;
import com.attendance_service.Repository.AttendanceRepository;
import com.attendance_service.ServiceImpl.AttendanceServiceImpl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class AutoCheckoutScheduler {

    private final AttendanceServiceImpl attendanceService;
    private final AttendanceRepository repository;

    // Runs every 10 minutes
    @Scheduled(cron = "0 */10 * * * *")
    public void autoCheckoutEmployees() {

        log.info("[SCHEDULER] Auto checkout scheduler started");

        LocalDate today = LocalDate.now();

        // Fetch employees who checked in but did NOT checkout
        List<Attendance> openAttendance = repository.findByDateAndTimeOutIsNull(today);

        log.info("[SCHEDULER] Found {} employees without checkout", openAttendance.size());

        for (Attendance attendance : openAttendance) {

            try {

                String empId = attendance.getEmployeeId();

                log.info("[SCHEDULER] Processing auto checkout for employee {}", empId);

                // Call your service method with autoCheckout=true
                attendanceService.checkOut(empId, true);

            } catch (Exception e) {

                log.error("[SCHEDULER] Auto checkout failed for employee {}",
                        attendance.getEmployeeId(), e);
            }
        }

        log.info("[SCHEDULER] Auto checkout scheduler completed");
    }
}