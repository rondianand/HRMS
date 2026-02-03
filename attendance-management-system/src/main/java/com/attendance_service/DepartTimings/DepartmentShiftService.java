package com.attendance_service.DepartTimings;

import org.springframework.stereotype.Service;
import java.time.LocalTime;
import java.util.Map;

@Service
public class DepartmentShiftService {

	// Map department → start and end time
	private final Map<String, DepartmentShift> shifts = Map.of("FD",
			new DepartmentShift(LocalTime.of(9, 0), LocalTime.of(18, 30)), "RD",
			new DepartmentShift(LocalTime.of(10, 0), LocalTime.of(19, 30)), "IT",
			new DepartmentShift(LocalTime.of(9, 0), LocalTime.of(18, 30)));

	public DepartmentShift getShift(String department) {
		return shifts.getOrDefault(department, new DepartmentShift(LocalTime.of(9, 0), LocalTime.of(18, 0)));
	}

	public static class DepartmentShift {
		private LocalTime startTime;
		private LocalTime endTime;

		public DepartmentShift(LocalTime startTime, LocalTime endTime) {
			this.startTime = startTime;
			this.endTime = endTime;
		}

		public LocalTime getStartTime() {
			return startTime;
		}

		public LocalTime getEndTime() {
			return endTime;
		}
	}
}
