package com.attendance_service.ServiceImpl;

import com.attendance_service.DTOs.AdminEmployeeAttendanceDTO;
import com.attendance_service.DTOs.AttendanceCheckInRequestDTO;
import com.attendance_service.DTOs.AttendanceResponseDTO;
import com.attendance_service.DTOs.AuditRequest;
import com.attendance_service.DTOs.UserResponse;
import com.attendance_service.DepartTimings.DepartmentShiftService;
import com.attendance_service.Entity.Attendance;
import com.attendance_service.Maper.AttendanceMapper;
import com.attendance_service.Repository.AttendanceRepository;
import com.attendance_service.Service.AttendanceService;
import com.attendance_service.Status.AttendanceStatus;
import com.attendance_service.userclient.AuditFeignClient;
import com.attendance_service.userclient.UserClient;
import com.attendance_service.SecurityConfig.CurrentUser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

	// Repository to access attendance table
	private final AttendanceRepository repository;

	// Mapper to convert Entity → DTO
	private final AttendanceMapper mapper;
    private final UserClient userClient;
    private final AuditFeignClient audit; // ✅ Injected for audit logging
	private final DepartmentShiftService departmentShiftService; // ✅ Injected properl
	
	
	
	
	

	/**
	 * ✅ CHECK-IN Purpose: - Allows logged-in employee to mark attendance for today
	 * - Prevents duplicate check-in on same day
	 */

	@Override
	public AttendanceResponseDTO checkIn(String employeeId, String department, String email, AttendanceCheckInRequestDTO dto) {
	    LocalDate today = LocalDate.now();
	    Attendance saved;

	    log.info("[SERVICE] checkIn called for employeeId={}, email={}, department={}, date={}",
	            employeeId, email, department, today);

	    try {
	        // Prevent duplicate check-in
	        repository.findByEmployeeIdAndDate(employeeId, today).ifPresent(a -> {
	            log.warn("[SERVICE] Employee {} already checked in today", employeeId);
	            throw new RuntimeException("Already checked in today");
	        });
    
	     // Get department from SecurityContext (HeaderAuthFilter or JwtAuthenticationFilter)
		    String depart= CurrentUser.getCurrentUser().getDepartment();
		    log.info("[SERVICE] Raw department from JWT: {}", department);
	        
	        // Get shift for the department
	        DepartmentShiftService.DepartmentShift shift = departmentShiftService.getShift(department);
	        log.info("[SERVICE] Shift for department {}: start={} end={}", 
	                department, shift.getStartTime(), shift.getEndTime());

	        // Determine status based on shift start time
	        LocalTime now = LocalTime.now();
	        String status = now.isBefore(shift.getStartTime()) ? AttendanceStatus.PRESENT : AttendanceStatus.LATE;
	        log.info("[SERVICE] Employee {} check-in at {} marked as {}", employeeId, now, status);

	        // Build attendance record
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

	        // Save to DB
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
	                //.ipAddress(CurrentUser.getCurrentUser().getIp())
	                .details(dto.toString())
	                .build();

	        audit.logAudit(audit1);
	        log.info("[AUDIT] Check-in audit saved for employee {}", employeeId);

	    } catch (Exception e) {
	        log.error("[SERVICE] Error during check-in for employee {}: {}", employeeId, e.getMessage(), e);

	        // Optional: log ERROR in audit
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
	                //.ipAddress(CurrentUser.getCurrentUser().getIp())
	                .details(dto.toString())
	                .build();

	        audit.logAudit(errorAudit);
	        log.info("[AUDIT] Check-in error audit saved for employee {}", employeeId);

	        throw e;
	    }

	    return mapper.toDto(saved);
	}



	/**
	 * ✅ CHECK-OUT Purpose: - Allows logged-in employee to mark time-out -
	 * Calculates total working hours
	 */

	@Override
	public AttendanceResponseDTO checkOut(String employeeId) {

	    LocalDate today = LocalDate.now();
	    log.info("[SERVICE] checkOut called for employeeId={}, date={}", employeeId, today);

	    Attendance saved;

	    try {
	        // 1️⃣ Fetch today's attendance
	        Attendance attendance = repository.findByEmployeeIdAndDate(employeeId, today)
	                .orElseThrow(() -> {
	                    log.warn("[SERVICE] No check-in found for employee {} today", employeeId);
	                    throw new RuntimeException("No check-in found today");
	                });

	        // 2️⃣ Prevent double check-out
	        if (attendance.getTimeOut() != null) {
	            log.warn("[SERVICE] Employee {} already checked out at {}", employeeId, attendance.getTimeOut());
	            throw new RuntimeException("Already checked out");
	        }

	        // 3️⃣ Determine department from attendance or JWT
	        String department = attendance.getDepartment() != null
	                ? attendance.getDepartment()
	                : CurrentUser.getCurrentUser().getDepartment();
	        log.info("[SERVICE] Using department '{}' for employee {}", department, employeeId);

	        // 4️⃣ Fetch shift for the department
	        DepartmentShiftService.DepartmentShift shift = departmentShiftService.getShift(department);
	        log.info("[SERVICE] Shift for department {}: start={} end={}", department, shift.getStartTime(), shift.getEndTime());

	        // 5️⃣ Calculate checkout time
	        LocalDateTime now = LocalDateTime.now();
	        LocalDateTime autoCheckoutTime = LocalDateTime.of(today, shift.getEndTime());

	        if (now.isAfter(autoCheckoutTime)) {
	            attendance.setTimeOut(autoCheckoutTime);
	            log.info("[SERVICE] Auto-checked out employee {} at {}", employeeId, autoCheckoutTime);
	        } else {
	            attendance.setTimeOut(now);
	            log.info("[SERVICE] Checked out employee {} at {}", employeeId, now);
	        }

	        // 6️⃣ Calculate total working duration
	        Duration duration = Duration.between(attendance.getTimeIn(), attendance.getTimeOut());
	        String totalHours = format(duration);
	        attendance.setTotalHours(totalHours);
	        log.info("[SERVICE] Employee {} total working hours: {}", employeeId, totalHours);

	        // 7️⃣ Save attendance
	        saved = repository.save(attendance);
	        log.info("[SERVICE] Attendance updated for employee {}", employeeId);

	        // ---------------- AUDIT ----------------
	        AuditRequest audit1 = AuditRequest.builder()
	                .user(employeeId)
	                .role(CurrentUser.getCurrentUser().getRole())
	                .level("UPDATE")
	                .action("CHECK_OUT")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message("Employee checked out at " + attendance.getTimeOut() + ", total hours " + totalHours)
	                .serviceName("ATTENDANCE-SERVICE")
	               // .ipAddress(CurrentUser.getCurrentUser().getIp())
	                .details("Attendance checkout details: " + attendance.toString())
	                .build();

	        audit.logAudit(audit1);
	        log.info("[AUDIT] Check-out audit saved for employee {}", employeeId);

	    } catch (Exception e) {
	        log.error("[SERVICE] Error during check-out for employee {}: {}", employeeId, e.getMessage(), e);

	        // Optional: log ERROR in audit
	        AuditRequest errorAudit = AuditRequest.builder()
	                .user(employeeId)
	                .role(CurrentUser.getCurrentUser().getRole())
	                .level("ERROR")
	                .action("CHECK_OUT_FAILED")
	                .module("ATTENDANCE")
	                .entity("Attendance")
	                .entityId(employeeId)
	                .message(e.getMessage())
	                .serviceName("ATTENDANCE-SERVICE")
	               // .ipAddress(CurrentUser.getCurrentUser().getIp())
	                .details("Attendance checkout attempt failed")
	                .build();

	        audit.logAudit(errorAudit);
	        log.info("[AUDIT] Check-out error audit saved for employee {}", employeeId);

	        throw e;
	    }

	    return mapper.toDto(saved);
	}


 

	/**
	 * ✅ GET ALL ATTENDANCE (LOGIN USER) Purpose: - Used by employee dashboard -
	 * Shows entire attendance history
	 */
	@Override
	public List<AttendanceResponseDTO> getAllAttendance(String employeeId) {
		return repository.findByEmployeeIdOrderByDateDesc(employeeId).stream().map(mapper::toDto).toList();
	}

	/**
	 * ✅ GET MONTHLY ATTENDANCE Purpose: - Used for monthly reports / salary
	 * calculation
	 */
	@Override
	public List<AttendanceResponseDTO> getMonthlyAttendance(String employeeId, int month, int year) {

		LocalDate start = LocalDate.of(year, month, 1);
		LocalDate end = start.withDayOfMonth(start.lengthOfMonth());

		return repository.findByEmployeeIdAndDateBetween(employeeId, start, end).stream().map(mapper::toDto).toList();
	}

	/**
	 * 🔧 Utility method Purpose: - Converts Duration → HH:mm:ss
	 */
	private String format(Duration d) {
		long h = d.toHours();
		long m = d.minusHours(h).toMinutes();
		long s = d.minusHours(h).minusMinutes(m).getSeconds();
		return String.format("%02d:%02d:%02d", h, m, s);
	}

	/**
	 * ✅ DATE RANGE ATTENDANCE WITH STATUS FILTER Purpose: - Used by frontend
	 * filters (ALL / PRESENT / ABSENT / LATE) - Automatically fills ABSENT days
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


	 @Override
	    @Transactional(readOnly = true)
	    public List<AdminEmployeeAttendanceDTO> getAttendanceForAdmin(
	            LocalDate from,
	            LocalDate to,
	            String status
	    ) {

	        CurrentUser admin = CurrentUser.getCurrentUser();
	        log.info("[ADMIN ATTENDANCE] Admin {}", admin.getEmployeeId());
	        
	        

	        // 1️⃣ Fetch employees created by this admin
	        List<UserResponse> employees = userClient.getMyEmployees();
	        if (employees.isEmpty()) {
	            return Collections.emptyList();
	        }

	        List<String> employeeIds = employees.stream()
	                .map(UserResponse::getEmployeeId)
	                .toList();

	        // 2️⃣ Normalize filters
	        String normalizedStatus =
	                status == null ? "all" : status.trim().toLowerCase();

	        boolean hasDateRange = from != null && to != null;

	        // 3️⃣ Fetch attendance (ONLY real data)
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

	        // 4️⃣ Group attendance by employeeId
	        Map<String, List<Attendance>> attendanceMap =
	                attendanceList.stream()
	                        .collect(Collectors.groupingBy(Attendance::getEmployeeId));

	        List<AdminEmployeeAttendanceDTO> result = new ArrayList<>();

	        // 5️⃣ Build response (NO empty arrays)
	        for (UserResponse emp : employees) {

	            List<Attendance> empAttendances =
	                    attendanceMap.getOrDefault(emp.getEmployeeId(), List.of());

	            List<AttendanceResponseDTO> attendanceDtoList =
	                    empAttendances.stream()
	                            .filter(a -> matchesStatus(normalizedStatus, a.getStatus()))
	                            .map(a -> AttendanceResponseDTO.builder()
	                                    .id(a.getId())
	                                    .employeeId(emp.getEmployeeId())
	                                    .date(a.getDate())
	                                    .status(a.getStatus())
	                                    .timeIn(a.getTimeIn())
	                                    .timeOut(a.getTimeOut())
	                                    .totalHours(a.getTotalHours())
	                                    .locationName(a.getLocationName())
	                                    .build())
	                            .sorted(Comparator.comparing(AttendanceResponseDTO::getDate).reversed())
	                            .toList();

	            // ❌ Skip employees with NO matching attendance
	            if (attendanceDtoList.isEmpty()) {
	                continue;
	            }

	            result.add(
	                    AdminEmployeeAttendanceDTO.builder()
	                            .employeeId(emp.getEmployeeId())
	                            .username(emp.getUsername())
	                            .department(emp.getDepartment())
	                            .profileImage(
	                                    emp.getProfileImage() != null
	                                            ? Base64.getEncoder().encodeToString(emp.getProfileImage())
	                                            : null
	                            )
	                            .dateOfJoining(emp.getDateOfJoining())
	                            .email(emp.getEmail())
	                            .phoneNumber(emp.getPhoneNumber())
	                            .createdByRole(emp.getCreatedByRole())   // ✅ add this
	                            .createdByName(emp.getCreatedByName()) 
	                            .attendance(attendanceDtoList)
	                            .build()
	            );
	        }

	        
	        audit.logAudit(AuditRequest.builder()
	                .user(CurrentUser.getCurrentUser().getEmployeeId())
	                .role(CurrentUser.getCurrentUser().getRole())
	                .level("READ")
	                .action("ADMIN_VIEW_ATTENDANCE")
	                .module("ATTENDANCE")
	                .entity("EmployeeAttendance")
	                .entityId("ALL")
	                .message("Admin fetched attendance report")
	                .serviceName("ATTENDANCE-SERVICE")
	                //.ipAddress(CurrentUser.getCurrentUser().getIp())
	                .details("from=" + from + ", to=" + to + ", status=" + status)
	                .build());
	        return result;
	    }

	    /**
	     * Matches attendance status according to business rules:
	     * - "all" → all statuses
	     * - "present" → PRESENT + LATE
	     * - "late" → only LATE
	     * - "absent" → only ABSENT
	     */
	    private boolean matchesStatus(String filterStatus, String actualStatus) {

	        if ("all".equalsIgnoreCase(filterStatus)) {
	            return true;
	        }

	        if ("present".equalsIgnoreCase(filterStatus)) {
	            // PRESENT includes LATE
	            return actualStatus.equalsIgnoreCase("present")
	                    || actualStatus.equalsIgnoreCase("late");
	        }

	        // late OR absent
	        return actualStatus.equalsIgnoreCase(filterStatus);
	    }
	
	   
}
