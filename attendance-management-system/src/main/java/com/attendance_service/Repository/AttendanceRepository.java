package com.attendance_service.Repository;

import com.attendance_service.Entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

	Optional<Attendance> findByEmployeeIdAndDate(String employeeId, LocalDate date);

	List<Attendance> findByEmployeeIdOrderByDateDesc(String employeeId);

	/** Fetch attendance for multiple employees */
	List<Attendance> findByEmployeeIdInOrderByDateDesc(List<String> employeeIds);

	List<Attendance> findByEmployeeIdInAndDateBetween(List<String> employeeIds, LocalDate from, LocalDate to);

	/** Optional: single employee date range query */
	@Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId "
			+ "AND FUNCTION('DATE', a.date) BETWEEN :start AND :end")
	List<Attendance> findByEmployeeIdAndDateBetween(@Param("employeeId") String employeeId,
			@Param("start") LocalDate start, @Param("end") LocalDate end);
	
	//Anand 
	long countByEmployeeIdAndStatusAndDateBetween(
	        String employeeId,
	        String status,
	        LocalDate start,
	        LocalDate end
	);
	
	// Fetch all attendance records for a specific date where timeOut is null (i.e., employees who haven't clocked out yet)
	//10-03-2026
	List<Attendance> findByDateAndTimeOutIsNull(LocalDate date);

	Optional<Attendance> findTopByEmployeeIdAndDateAndTimeOutIsNullOrderByTimeInDesc(String employeeId,
			LocalDate today);

	List<Attendance> findByTimeOutIsNull();
}