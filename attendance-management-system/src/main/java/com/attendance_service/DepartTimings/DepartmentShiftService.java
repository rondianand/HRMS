package com.attendance_service.DepartTimings;

import org.springframework.stereotype.Service;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class DepartmentShiftService {

    private final Map<String, DepartmentShift> shiftMap = new HashMap<>();

    public DepartmentShiftService() {
        // Add all departments with short forms and full forms
        addDepartmentShift("FD", "FullStack Developer", LocalTime.of(9, 0), LocalTime.of(18, 30));
        addDepartmentShift("RD", "Research and Development", LocalTime.of(10, 0), LocalTime.of(19, 30));
        addDepartmentShift("IT", "Information Technology", LocalTime.of(9, 0), LocalTime.of(18, 30));
    }

    private void addDepartmentShift(String shortForm, String fullForm, LocalTime startTime, LocalTime endTime) {
        DepartmentShift shift = new DepartmentShift(startTime, endTime);
        shiftMap.put(shortForm.toUpperCase(), shift);
        shiftMap.put(fullForm.toUpperCase(), shift);
    }

    public DepartmentShift getShift(String department) {
        if (department == null) {
            return new DepartmentShift(LocalTime.of(9, 0), LocalTime.of(18, 0));
        }

        // Normalize input to uppercase
        String key = department.trim().toUpperCase();

        // Return mapped shift or default
        return shiftMap.getOrDefault(key, new DepartmentShift(LocalTime.of(9, 0), LocalTime.of(18, 0)));
    }

    // Inner class to store shift times
    public static class DepartmentShift {
        private LocalTime startTime;
        private LocalTime endTime;

        public DepartmentShift(LocalTime startTime, LocalTime endTime) {
            this.startTime = startTime;
            this.endTime = endTime;
        }

        public LocalTime getStartTime() { return startTime; }
        public LocalTime getEndTime() { return endTime; }
    }
}
