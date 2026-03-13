package com.attendance_service.DepartTimings;

import org.springframework.stereotype.Service;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class DepartmentShiftService {

    private final Map<String, DepartmentShift> shiftMap = new HashMap<>();

    public DepartmentShiftService() {

        /** Add all departments with short forms and full forms */

        // FD → grace 1 minute
        addDepartmentShift("FD", "FullStack Developer",
                LocalTime.of(9, 0),
                LocalTime.of(18, 30),
                3);

        // RD → no grace
        addDepartmentShift("RD", "Research and Development",
                LocalTime.of(10, 0),
                LocalTime.of(19, 30),
               3);

        
        // IT → grace 1 minute
        addDepartmentShift("IT", "Information Technology",
                LocalTime.of(9, 0),
                LocalTime.of(18, 30),
                3);
    }

    /** Added graceMinutes parameter */
    private void addDepartmentShift(String shortForm,
                                    String fullForm,
                                    LocalTime startTime,
                                    LocalTime endTime,
                                    int graceMinutes) {

        DepartmentShift shift = new DepartmentShift(startTime, endTime, graceMinutes);

        shiftMap.put(shortForm.toUpperCase(), shift);
        shiftMap.put(fullForm.toUpperCase(), shift);
    }

    public DepartmentShift getShift(String department) {

        if (department == null) {
            return new DepartmentShift(
                    LocalTime.of(9, 0),
                    LocalTime.of(18, 0),
                    0);
        }

        String key = department.trim().toUpperCase();

        return shiftMap.getOrDefault(
                key,
                new DepartmentShift(
                        LocalTime.of(9, 0),
                        LocalTime.of(18, 0),
                        0));
    }

    /** Inner class to store shift times */
    public static class DepartmentShift {

        private LocalTime startTime;
        private LocalTime endTime;

        /** Grace minutes */
        private int graceMinutes;

        public DepartmentShift(LocalTime startTime,
                               LocalTime endTime,
                               int graceMinutes) {

            this.startTime = startTime;
            this.endTime = endTime;
            this.graceMinutes = graceMinutes;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public LocalTime getEndTime() {
            return endTime;
        }

        public int getGraceMinutes() {
            return graceMinutes;
        }

        /** Late threshold calculation */
        public LocalTime getLateThreshold() {
            return startTime.plusMinutes(graceMinutes);
        }
    }
}