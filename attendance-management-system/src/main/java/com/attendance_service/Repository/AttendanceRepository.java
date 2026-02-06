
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

    // ✅ Fetch attendance for multiple employees
    List<Attendance> findByEmployeeIdInOrderByDateDesc(List<String> employeeIds);

    List<Attendance> findByEmployeeIdInAndDateBetween(
            List<String> employeeIds,
            LocalDate from,
            LocalDate to
    );

    // Optional: single employee date range query
    @Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId " +
            "AND FUNCTION('DATE', a.date) BETWEEN :start AND :end")
    List<Attendance> findByEmployeeIdAndDateBetween(
            @Param("employeeId") String employeeId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end
    );
}




//
//public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
//
//	Optional<Attendance> findByEmployeeIdAndDate(String employeeId, LocalDate date);
//
//	List<Attendance> findByEmployeeIdOrderByDateDesc(String employeeId);
//
//	// ✅ Works even if date column is DATETIME
//	@Query("SELECT a FROM Attendance a " + "WHERE a.employeeId = :employeeId "
//			+ "AND FUNCTION('DATE', a.date) BETWEEN :start AND :end")
//	List<Attendance> findByEmployeeIdAndDateBetween(@Param("employeeId") String employeeId,
//			@Param("start") LocalDate start, @Param("end") LocalDate end);
//	
//
//	List<Attendance> findByEmployeeIdInAndDateBetween(
//	        List<String> employeeIds,
//	        LocalDate from,
//	        LocalDate to
//	);
//	
//	
//
//}
