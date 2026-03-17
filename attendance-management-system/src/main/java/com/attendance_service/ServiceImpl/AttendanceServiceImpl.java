package com.attendance_service.ServiceImpl;

import com.attendance_service.DTOs.*;

import com.attendance_service.DepartTimings.DepartmentShiftService;
import com.attendance_service.Entity.Attendance;
import com.attendance_service.Maper.AttendanceMapper;
import com.attendance_service.Repository.AttendanceRepository;
import com.attendance_service.Service.AttendanceService;
import com.attendance_service.Status.AttendanceStatus;
import com.attendance_service.exception.AttendanceException;
import com.attendance_service.userclient.*;

import com.attendance_service.SecurityConfig.CurrentUser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

	private final AttendanceRepository repository;
	private final AttendanceMapper mapper;
	private final UserClient userClient;
	private final AuditFeignClient audit;
	private final DepartmentShiftService departmentShiftService;
	private final NotificationClient notificationClient;
	private final LeaveServiceFeignClient leaveServiceFeignClient;

	/**
	 * - CHECK-IN Purpose: - Allows logged-in employee to mark attendance for today
	 * - Prevents duplicate check-in on same day
	 */
	/**
	 * - CHECK-IN
	 * Purpose:
	 * - Allows logged-in employee to mark attendance for today
	 * - Prevents duplicate check-in on same day
	 */
	/**
	 * ===============================================================
	 * CHECK-IN SERVICE METHOD
	 * ===============================================================
	 *
	 * Purpose:
	 * --------
	 * This method allows a logged-in employee to mark their daily attendance
	 * by performing a CHECK-IN operation. It records the employee's check-in
	 * time along with location details and determines the attendance status
	 * based on department shift timings.
	 *
	 * Main Responsibilities:
	 * ----------------------
	 * 1. Allows a logged-in employee to check-in for the current day.
	 * 2. Prevents duplicate attendance entries for the same employee on the same date.
	 * 3. Retrieves department shift timings from DepartmentShiftService.
	 * 4. Validates check-in time based on department shift rules:
	 *      - Blocks check-in BEFORE shift start time.
	 *      - Blocks check-in AFTER shift end time.
	 *      - Allows check-in only within the allowed shift window.
	 * 5. Determines attendance status based on grace period:
	 *      - PRESENT  -> If employee checks in within grace time.
	 *      - LATE     -> If employee checks in after grace time.
	 * 6. Stores employee location information (latitude, longitude, location name).
	 * 7. Saves the attendance record in the database.
	 * 8. Creates an audit log entry for monitoring and compliance.
	 * 9. Sends a notification confirming successful check-in.
	 *
	 * Department Based Shift Handling:
	 * --------------------------------
	 * Each department has different shift timings.
	 *
	 * Example:
	 *      FD (FullStack Developer)      : 09:00 - 18:30
	 *      IT (Information Technology)   : 09:00 - 18:30
	 *      RD (Research and Development) : 10:00 - 19:30
	 *
	 * The shift configuration is managed in:
	 *      DepartmentShiftService
	 *
	 * Security Context Usage:
	 * -----------------------
	 * Employee details such as employeeId, role, and department are obtained
	 * from the authenticated JWT token via SecurityContext.
	 *
	 * Additional Services Used:
	 * -------------------------
	 * AttendanceRepository      -> For storing attendance records
	 * DepartmentShiftService    -> For retrieving department shift timings
	 * AuditService              -> For logging audit events
	 * NotificationClient        -> For sending check-in notifications
	 *
	 * Returns:
	 * --------
	 * AttendanceResponseDTO containing the saved attendance details.
	 *
	 * Exceptions:
	 * -----------
	 * AttendanceException is thrown when:
	 *      - Employee already checked in for the day
	 *      - Check-in is attempted before shift start time
	 *      - Check-in is attempted after shift end time
	 *
	 * ===============================================================
	 */
	
	
	@Override
	public AttendanceResponseDTO checkIn(String employeeId, String department, String email,
	        AttendanceCheckInRequestDTO dto) {

	    LocalDate today = LocalDate.now();
	    Attendance saved;

	    log.info("[SERVICE] checkIn called for employeeId={}, email={}, department={}, date={}",
	            employeeId, email, department, today);

	    try {

	        /** Prevent duplicate check-in */
	        repository.findByEmployeeIdAndDate(employeeId, today).ifPresent(a -> {
	            log.warn("[SERVICE] Employee {} already checked in today", employeeId);
	            throw new AttendanceException("Employee already checked in today");
	        });

	        /**
	         * Get department from SecurityContext (HeaderAuthFilter or JwtAuthenticationFilter)
	         * String depart = CurrentUser.getCurrentUser().getDepartment();
	         */
	        log.info("[SERVICE] Raw department from JWT: {}", department);

	        /** Get shift for the department */
	        DepartmentShiftService.DepartmentShift shift = departmentShiftService.getShift(department);

	        log.info("[SERVICE] Shift for department {}: start={} end={}",
	                department,
	                shift.getStartTime(),
	                shift.getEndTime());

	        /** Current time */
	        LocalTime now = LocalTime.now();

	        /**
	         * =====================================================
	         * NEW VALIDATION (DO NOT CHANGE EXISTING LOGIC)
	         * =====================================================
	         */

	        /** Block check-in BEFORE shift start */
	        if (now.isBefore(shift.getStartTime())) {
	            log.warn("[SERVICE] Employee {} tried to check-in before shift start time {}", employeeId,
	                    shift.getStartTime());
	            throw new AttendanceException(
	                    "Check-in not allowed before shift start time: " + shift.getStartTime());
	        }

	        /** Block check-in AFTER shift end */
	        if (now.isAfter(shift.getEndTime())) {
	            log.warn("[SERVICE] Employee {} tried to check-in after shift end time {}", employeeId,
	                    shift.getEndTime());
	            throw new AttendanceException(
	                    "Check-in not allowed after shift end time: " + shift.getEndTime());
	        }

	        /**
	         * =====================================================
	         * EXISTING LOGIC CONTINUES (UNCHANGED)
	         * =====================================================
	         */

	        /** Determine status based on shift start time + grace time */
	        String status = now.isAfter(shift.getLateThreshold())
	                ? AttendanceStatus.LATE
	                : AttendanceStatus.PRESENT;

	        log.info("[SERVICE] Employee {} check-in at {} marked as {}",
	                employeeId, now, status);

	        /** Build attendance record */
	        Attendance attendance = Attendance.builder()
	                .employeeId(employeeId)
	                .email(email)
	                .department(department)
	                .date(today)
	                .timeIn(LocalDateTime.now())
	                .latitude(dto.getLatitude())
	                .longitude(dto.getLongitude())
	                .locationName(dto.getLocationName())
	                .status(status)
	                .build();

	        /** Save to DB */
	        saved = repository.save(attendance);

	        log.info("[SERVICE] Attendance saved for employee {}", employeeId);

	        // ---------------- AUDIT ----------------
	        AuditRequest audit1 = AuditRequest.builder()
	                .user(employeeId)
	                .role(CurrentUser.getCurrentUser().getRole())
	                .level("CREATE")
	                .action("CHECK_IN")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message("Employee checked in with status " + status)
	                .serviceName("ATTENDANCE-SERVICE")
	                .details(dto.toString())
	                .build();

	        audit.logAudit(audit1);

	        log.info("[AUDIT] Check-in audit saved for employee {}", employeeId);

	    } catch (Exception e) {

	        log.error("[SERVICE] Error during check-in for employee {}: {}",
	                employeeId, e.getMessage(), e);

	        AuditRequest errorAudit = AuditRequest.builder()
	                .user(employeeId)
	                .role(CurrentUser.getCurrentUser().getRole())
	                .level("ERROR")
	                .action("CHECK_IN_FAILED")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message(e.getMessage())
	                .serviceName("ATTENDANCE-SERVICE")
	                .details(dto.toString())
	                .build();

	        audit.logAudit(errorAudit);

	        log.info("[AUDIT] Check-in error audit saved for employee {}", employeeId);

	        throw e;
	    }

	    String title = "CheckedIn : " + LocalDateTime.now();

	    NotificationDto dto2 = new NotificationDto();
	    dto2.setCreatedBy(employeeId);
	    dto2.setEmployeeId(employeeId);
	    dto2.setMessage("CheckIn Sucessfull: " + dto.getLocationName());
	    dto2.setTitle(title);

	    notificationClient.createNotificationForServices(dto2);

	    return mapper.toDto(saved);
	}
	
	/**
	 * CHECK-OUT Purpose: - Allows logged-in employee to mark time-out Calculates
	 * total working hours
	 */

	@Override
	@Transactional
	public AttendanceResponseDTO checkOut(String employeeId, boolean autoCheckout) {

		
		log.info("Auto checkout triggered for employee {}", employeeId);
	    LocalDate today = LocalDate.now();
	    log.info("[SERVICE] checkOut called for employeeId={}, autoCheckout={}, date={}", employeeId, autoCheckout,
	            today);

	    Attendance saved;

	    try {

	        // 1️⃣ Fetch today's attendance
	    	Attendance attendance = repository
	    	        .findTopByEmployeeIdAndDateAndTimeOutIsNullOrderByTimeInDesc(employeeId, today)
	    	        .orElse(null);

	    	if (attendance == null) {
	    	    log.error("[SERVICE] No attendance found during auto checkout for {}", employeeId);
	    	    throw new RuntimeException("Attendance record missing for auto checkout");
	    	}
	        // 2️⃣ Prevent double checkout
	        if (attendance.getTimeOut() != null) {

	            if (autoCheckout) {
	                log.info("[SERVICE] Employee {} already checked out, skipping auto checkout", employeeId);
	                return mapper.toDto(attendance);
	            }

	            log.warn("[SERVICE] Employee {} already checked out at {}", employeeId, attendance.getTimeOut());
	            throw new AttendanceException("Already checked out");
	        }

	        // 3️⃣ Determine department
	        String department;

	        if (attendance.getDepartment() != null) {
	            department = attendance.getDepartment();
	        } else {

	            // Scheduler will not have CurrentUser
	            if (autoCheckout) {
	                log.error("[SERVICE] Department missing for employee {} during auto checkout", employeeId);
	                throw new RuntimeException("Department missing for employee");
	            }

	            department = CurrentUser.getCurrentUser().getDepartment();
	        }

	        // 4️⃣ Fetch shift
	        DepartmentShiftService.DepartmentShift shift = departmentShiftService.getShift(department);

	        LocalDateTime now = LocalDateTime.now();
	        LocalDateTime shiftEndTime = LocalDateTime.of(today, shift.getEndTime());

	        // 5️⃣ Determine checkout time
	        if (autoCheckout) {

	            attendance.setTimeOut(shiftEndTime);
	            log.info("[SERVICE] Auto checkout applied for employee {} at {}", employeeId, shiftEndTime);

	        } else {

	            if (now.isAfter(shiftEndTime)) {
	                attendance.setTimeOut(shiftEndTime);
	                log.info("[SERVICE] Late manual checkout adjusted to shift end {}", shiftEndTime);
	            } else {
	                attendance.setTimeOut(now);
	                log.info("[SERVICE] Manual checkout employee {} at {}", employeeId, now);
	            }
	        }

	        // 6️⃣ Calculate working hours
	        Duration duration = Duration.between(attendance.getTimeIn(), attendance.getTimeOut());
	        String totalHours = format(duration);
	        attendance.setTotalHours(totalHours);

	        // 7️⃣ Save attendance
	        saved = repository.save(attendance);
	        log.info("Auto checkout triggered for employee {}", employeeId);
	        // 8️⃣ AUDIT
	        String role = autoCheckout ? "SYSTEM" : CurrentUser.getCurrentUser().getRole();

	        AuditRequest audit1 = AuditRequest.builder()
	                .user(employeeId)
	                .role(role)
	                .level("UPDATE")
	                .action(autoCheckout ? "AUTO_CHECK_OUT" : "CHECK_OUT")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message("Employee checked out at " + attendance.getTimeOut() + ", total hours " + totalHours)
	                .serviceName("ATTENDANCE-SERVICE")
	                .details("Attendance checkout details: " + attendance.toString())
	                .build();

	        audit.logAudit(audit1);

	    } catch (Exception e) {

	        log.error("[SERVICE] Error during check-out for employee {}: {}", employeeId, e.getMessage(), e);

	        String role = autoCheckout ? "SYSTEM" : CurrentUser.getCurrentUser().getRole();

	        AuditRequest errorAudit = AuditRequest.builder()
	                .user(employeeId)
	                .role(role)
	                .level("ERROR")
	                .action("CHECK_OUT_FAILED")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message(e.getMessage())
	                .serviceName("ATTENDANCE-SERVICE")
	                .details("Attendance checkout attempt failed")
	                .build();

	        audit.logAudit(errorAudit);

	        throw e;
	    }

	    // 9️⃣ Notification only for manual checkout
	    if (!autoCheckout) {

	        String title = "CheckedOut : " + LocalDateTime.now();

	        NotificationDto dto2 = new NotificationDto();
	        dto2.setCreatedBy(employeeId);
	        dto2.setEmployeeId(employeeId);
	        dto2.setMessage("CheckOut Successful");
	        dto2.setTitle(title);

	        notificationClient.createNotificationForServices(dto2);
	    }

	    return mapper.toDto(saved);
	}

		
	/**
	 * GET ALL ATTENDANCE (LOGIN USER) Purpose: - Used by employee dashboard - Shows
	 * entire attendance history
	 */
	@Override
	public List<AttendanceResponseDTO> getAllAttendance(String employeeId) {
		return repository.findByEmployeeIdOrderByDateDesc(employeeId).stream().map(mapper::toDto).toList();
	}

	/**
	 * GET MONTHLY ATTENDANCE Purpose: - Used for monthly reports / salary
	 * calculation
	 */
	@Override
	public List<AttendanceResponseDTO> getMonthlyAttendance(String employeeId, int month, int year) {

		LocalDate start = LocalDate.of(year, month, 1);
		LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

		return repository.findByEmployeeIdAndDateBetween(employeeId, start, end).stream().map(mapper::toDto).toList();
	}

	/**
	 * Utility method Purpose: - Converts Duration → HH:mm:ss
	 */
	private String format(Duration d) {
		long h = d.toHours();
		long m = d.minusHours(h).toMinutes();
		long s = d.minusHours(h).minusMinutes(m).getSeconds();
		return String.format("%02d:%02d:%02d", h, m, s);
	}

	/**
	 * DATE RANGE ATTENDANCE WITH STATUS FILTER Purpose: - Used by frontend filters
	 * (ALL / PRESENT / ABSENT / LATE) - Automatically fills ABSENT days
	 */
	@Override
	public List<AttendanceResponseDTO> getAttendanceBetweenDates(String employeeId, LocalDate start, LocalDate end,
			String status) {

		List<Attendance> records = repository.findByEmployeeIdAndDateBetween(employeeId, start, end);

		Map<LocalDate, Attendance> attendanceMap = records.stream()
				.collect(Collectors.toMap(Attendance::getDate, a -> a));

		List<AttendanceResponseDTO> result = new ArrayList<>();

		String normalizedStatus = status == null ? AttendanceStatus.ALL : status.trim().toLowerCase();

		for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {

			Attendance attendance = attendanceMap.get(date);

			// -------- ABSENT DAY --------
			if (attendance == null) {
				if (normalizedStatus.equalsIgnoreCase(AttendanceStatus.ALL)
						|| normalizedStatus.equalsIgnoreCase(AttendanceStatus.ABSENT)) {

					result.add(AttendanceResponseDTO.builder().employeeId(employeeId).date(date)
							.status(AttendanceStatus.ABSENT).build());
				}
				continue;
			}

			// -------- PRESENT / LATE DAY --------
			String dayStatus = attendance.getStatus();

			boolean include = normalizedStatus.equalsIgnoreCase(AttendanceStatus.ALL)
					|| (normalizedStatus.equalsIgnoreCase(AttendanceStatus.PRESENT)
							&& (dayStatus.equalsIgnoreCase(AttendanceStatus.PRESENT)
									|| dayStatus.equalsIgnoreCase(AttendanceStatus.LATE)))
					|| (normalizedStatus.equalsIgnoreCase(AttendanceStatus.LATE)
							&& dayStatus.equalsIgnoreCase(AttendanceStatus.LATE));

			if (include) {
				result.add(mapper.toDto(attendance));
			}
		}

		return result.stream().sorted(Comparator.comparing(AttendanceResponseDTO::getDate).reversed()).toList();
	}

	public List<AttendanceDTO> getAttendancePercentage() {

		return repository.findAll().stream().collect(Collectors.groupingBy(Attendance::getEmployeeId)).entrySet()
				.stream().map(entry -> {
					long total = entry.getValue().size();
					long present = entry.getValue().stream().filter(a -> a.getStatus().equals("PRESENT")).count();

					AttendanceDTO dto = new AttendanceDTO();
					dto.setEmployeeId(entry.getKey());
					dto.setAttendancePercentage((present * 100.0) / total);
					return dto;
				}).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<AdminEmployeeAttendanceDTO> getAttendanceForAdmin(LocalDate from, LocalDate to, String status) {

	    CurrentUser admin = CurrentUser.getCurrentUser();
	    log.info("[ADMIN ATTENDANCE] Admin {}", admin.getEmployeeId());

	    /** 1️) Fetch employees created by this admin */
	    List<UserResponse> employees = userClient.getMyEmployees();
	    if (employees.isEmpty()) {
	        return Collections.emptyList();
	    }

	    List<String> employeeIds = employees.stream().map(UserResponse::getEmployeeId).toList();

	    /** 2️) Normalize filters */
	    String normalizedStatus = status == null ? "all" : status.trim().toLowerCase();

	    boolean hasDateRange = from != null && to != null;

	    /** 3️) Fetch attendance (ONLY real data) */
	    List<Attendance> attendanceList;
	    if (hasDateRange) {
	        // Filter by employeeIds and date range
	        attendanceList = repository.findByEmployeeIdInAndDateBetween(employeeIds, from, to);
	    } else {
	        // status-only OR all → fetch all attendance for these employees
	        attendanceList = repository.findByEmployeeIdInOrderByDateDesc(employeeIds);
	    }

	    if (attendanceList.isEmpty()) {
	        return Collections.emptyList();
	    }

	    /** 4️) Group attendance by employeeId */
	    Map<String, List<Attendance>> attendanceMap = attendanceList.stream()
	            .collect(Collectors.groupingBy(Attendance::getEmployeeId));

	    List<AdminEmployeeAttendanceDTO> result = new ArrayList<>();

	    /** 5️) Build response (NO empty arrays) */
	    for (UserResponse emp : employees) {

	        String role = emp.getRole();   // 👈 correct field

	        // SUPER_ADMIN → can see ADMIN + PROJECT_MANAGER
	        if ("SUPER_ADMIN".equalsIgnoreCase(admin.getRole())) {

	            if (!(role.equalsIgnoreCase("ADMIN") ||
	                  role.equalsIgnoreCase("PROJECT_MANAGER"))) {
	                continue;
	            }
	        }

	        // ADMIN → can see EMPLOYEE only
	        if ("ADMIN".equalsIgnoreCase(admin.getRole())) {

	            if (!role.equalsIgnoreCase("EMPLOYEE")) {
	                continue;
	            }
	        }

	        List<Attendance> empAttendances =
	                attendanceMap.getOrDefault(emp.getEmployeeId(), List.of());

	        List<AttendanceResponseDTO> attendanceDtoList = empAttendances.stream()
	                .filter(a -> matchesStatus(normalizedStatus, a.getStatus()))
	                .map(a -> AttendanceResponseDTO.builder().id(a.getId()).employeeId(emp.getEmployeeId())
	                        .date(a.getDate()).status(a.getStatus()).timeIn(a.getTimeIn()).timeOut(a.getTimeOut())
	                        .totalHours(a.getTotalHours()).locationName(a.getLocationName()).build())
	                .sorted(Comparator.comparing(AttendanceResponseDTO::getDate).reversed()).toList();

	        // Skip employees with NO matching attendance
	        if (attendanceDtoList.isEmpty()) {
	            continue;
	        }

	        result.add(
	                AdminEmployeeAttendanceDTO.builder().employeeId(emp.getEmployeeId()).username(emp.getUsername())
	                        .department(emp.getDepartment())
	                        .profileImage(emp.getProfileImage() != null
	                                ? Base64.getEncoder().encodeToString(emp.getProfileImage())
	                                : null)
	                        .dateOfJoining(emp.getDateOfJoining()).email(emp.getEmail())
	                        .phoneNumber(emp.getPhoneNumber()).createdByRole(emp.getCreatedByRole())
	                        .createdByName(emp.getCreatedByName()).userType(emp.getUserType())
	                        .attendance(attendanceDtoList).build());
	    }

	    audit.logAudit(AuditRequest.builder().user(CurrentUser.getCurrentUser().getEmployeeId())
	            .role(CurrentUser.getCurrentUser().getRole()).level("READ").action("ADMIN_VIEW_ATTENDANCE")
	            .module("ATTENDANCE").entity("EmployeeAttendance").entityId("ALL")
	            .message("Admin fetched attendance report").serviceName("ATTENDANCE-SERVICE")
	            .details("from=" + from + ", to=" + to + ", status=" + status).build());

	    return result;
	}
	/**
	 * Matches attendance status according to business rules: - "all" → all statuses
	 * - "present" → PRESENT + LATE - "late" → only LATE - "absent" → only ABSENT
	 */
	private boolean matchesStatus(String filterStatus, String actualStatus) {

		if ("all".equalsIgnoreCase(filterStatus)) {
			return true;
		}

		if ("present".equalsIgnoreCase(filterStatus)) {
			return actualStatus.equalsIgnoreCase("present") || actualStatus.equalsIgnoreCase("late");
		}
		return actualStatus.equalsIgnoreCase(filterStatus);
	}

	
	
	
	//////////// ATTENDANCE ANALYTICS (MONTHLY / QUARTERLY / YEARLY) ////////////

	public long getWorkingDays(LocalDate start, LocalDate end) {

		long totalDays = ChronoUnit.DAYS.between(start, end) + 1;

		long weekends = 0;

		for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {

			DayOfWeek day = date.getDayOfWeek();

			if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
				weekends++;
			}
		}

		// remove weekends
		return totalDays - weekends;
	}

	private AttendanceAnayticsResponse calculateAnalytics(String employeeId, LocalDate start, LocalDate end) {

		// 1️⃣ Count PRESENT
		long presentDays = repository.countByEmployeeIdAndStatusAndDateBetween(employeeId, AttendanceStatus.PRESENT,
				start, end);

		// 2️⃣ Count LATE
		long lateDays = repository.countByEmployeeIdAndStatusAndDateBetween(employeeId, AttendanceStatus.LATE, start,
				end);

		presentDays = presentDays + lateDays;

		// 3️⃣ GET WORKING DAYS FROM LEAVE SERVICE
		long workingDays = 0;

		try {

			workingDays = leaveServiceFeignClient.getWorkingDays(start.toString(), end.toString());

		} catch (Exception e) {

			log.error("Leave service call failed", e);

			// fallback
			workingDays = getWorkingDays(start, end);

		}

		// 4️⃣ ABSENT DAYS
		long absentDays = workingDays - presentDays;

		if (absentDays < 0) {
			absentDays = 0;
		}

		// 5️⃣ PERCENTAGE
		double percentage = workingDays == 0 ? 0 : (presentDays * 100.0) / workingDays;

		return new AttendanceAnayticsResponse(presentDays, absentDays, percentage);
	}


	@Override
	public AttendanceAnayticsResponse getMonthly(String employeeId, int year, int month) {

		LocalDate start = LocalDate.of(year, month, 1);
		LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

		return calculateAnalytics(employeeId, start, end);
	}

	@Override
	public AttendanceAnayticsResponse getQuarterly(String employeeId, int year, int quarter) {

		int startMonth = (quarter - 1) * 3 + 1;

		LocalDate start = LocalDate.of(year, startMonth, 1);
		LocalDate end = start.plusMonths(2).withDayOfMonth(start.plusMonths(2).lengthOfMonth());

		return calculateAnalytics(employeeId, start, end);
	}

	@Override
	public AttendanceAnayticsResponse getYearly(String employeeId, int year) {

		LocalDate start = LocalDate.of(year, 1, 1);
		LocalDate end = LocalDate.of(year, 12, 31);

		return calculateAnalytics(employeeId, start, end);
	}

}