package com.thrikaal.repo;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.thrikaal.entity.LeaveRequest;

/**
 * Repository interface for managing LeaveRequest entities.
 *
 * Handles retrieval and validation of employee leave requests, including
 * overlap checks and status-based filtering.
 */
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

	/**
	 * Retrieves all leave requests submitted by a specific employee.
	 *
	 * @param employeeId unique identifier of the employee
	 * @return list of leave requests
	 */
	List<LeaveRequest> findByEmployeeId(String employeeId);

	/**
	 * Retrieves leave requests for an employee filtered by status. Status
	 * comparison is case-insensitive.
	 *
	 * @param employeeId unique identifier of the employee
	 * @param status     leave request status (e.g., PENDING, APPROVED, REJECTED)
	 * @return list of matching leave requests
	 */
	List<LeaveRequest> findByEmployeeIdAndStatusIgnoreCase(String employeeId, String status);

	/**
	 * Checks whether the given leave date range overlaps with any existing leave
	 * request for the employee.
	 *
	 * Used to prevent duplicate or conflicting leave applications.
	 *
	 * @param employeeId unique identifier of the employee
	 * @param startDate  requested leave start date
	 * @param endDate    requested leave end date
	 * @return true if an overlapping leave exists, false otherwise
	 */
	@Query("SELECT CASE WHEN COUNT(l) > 0 THEN true ELSE false END FROM LeaveRequest l "
			+ "WHERE l.employeeId = :employeeId AND " + "((:startDate BETWEEN l.startDate AND l.endDate) OR "
			+ " (:endDate BETWEEN l.startDate AND l.endDate) OR " + " (l.startDate BETWEEN :startDate AND :endDate))")
	boolean existsByEmployeeIdAndDateOverlap(@Param("employeeId") String employeeId,
			@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

	/**
	 * Retrieves leave requests by status. Typically used for fetching pending
	 * requests for admin review.
	 *
	 * @param pending leave request status
	 * @return list of leave requests with the given status
	 * 
	 *         List<LeaveRequest> findByStatus(String pending); List<LeaveRequest>
	 *         findByStatusNot(String status);
	 */

	/** Method to find pending leave requests, sorted by the latest first */
	@Query("SELECT lr FROM LeaveRequest lr WHERE lr.status = 'PENDING' ORDER BY lr.startDate DESC")
	List<LeaveRequest> findByStatusPendingSorted();

	/**
	 * Method to find leave requests that are NOT pending (approved, rejected,
	 * etc.), sorted by the latest first
	 */
	@Query("SELECT lr FROM LeaveRequest lr WHERE lr.status != 'PENDING' ORDER BY lr.startDate DESC")
	List<LeaveRequest> findByStatusNotPendingSorted();

	/** Method to delete a LeaveRequest by its ID */
	void deleteByLeaveId(Long leaveId);
	
	 List<LeaveRequest> findByEmployeeIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
	            String employeeId,
	            String status,
	            LocalDate endDate,
	            LocalDate startDate
	    );

	 List<LeaveRequest> findByEmployeeIdAndStartDateBetween(
		        String employeeId,
		        LocalDate startDate,
		        LocalDate endDate
		);
}
