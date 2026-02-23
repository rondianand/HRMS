package com.thrikaal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.thrikaal.entity.Ticket;

/**
 * Repository interface for Ticket entity persistence.
 *
 * Handles database operations related to: - Ticket creation and retrieval -
 * Ticket lookups by employee or ticket identifier - Generating the next ticket
 * number based on year
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
<<<<<<< HEAD

    List<Ticket> findByEmployeeId(String employeeId);

    Optional<Ticket> findByTicketId(String ticketId);

    @Query(value = "SELECT ticket_id FROM ticket WHERE ticket_id LIKE CONCAT('TICKET-', :year, '-%') ORDER BY ticket_id DESC LIMIT 1", nativeQuery = true)
    String findMaxTicketIdByYear(@Param("year") int year);

    List<Ticket> findByEmployeeIdIn(List<String> employeeIds);
}
=======

	/**
	 * Fetches all tickets raised by a specific employee.
	 *
	 * @param employeeId employee identifier
	 * @return list of tickets created by the employee
	 */
	List<Ticket> findByEmployeeId(String employeeId);

	/**
	 * Finds a ticket using the business ticket identifier.
	 *
	 * @param ticketId unique ticket reference (e.g., TICKET-2026-0001)
	 * @return ticket if present
	 */
	Optional<Ticket> findByTicketId(String ticketId);

	/**
	 * Retrieves the most recent ticket ID for the given year.
	 *
	 * Used for generating the next sequential ticket number.
	 *
	 * @param year current year
	 * @return latest ticket ID for the year or null if none exists
	 */
	@Query(value = "SELECT ticket_id FROM ticket " + "WHERE ticket_id LIKE CONCAT('TICKET-', :year, '-%') "
			+ "ORDER BY ticket_id DESC LIMIT 1", nativeQuery = true)
	String findMaxTicketIdByYear(@Param("year") int year);

	/**
	 * Fetches tickets raised by a list of employees.
	 *
	 * Commonly used for admin or manager views to see tickets from subordinate
	 * employees.
	 *
	 * @param employeeIds list of employee identifiers
	 * @return list of matching tickets
	 */
	List<Ticket> findByEmployeeIdIn(List<String> employeeIds);
}
>>>>>>> main
