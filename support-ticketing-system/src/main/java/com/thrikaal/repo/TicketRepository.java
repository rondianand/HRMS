package com.thrikaal.repo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.thrikaal.entity.Ticket;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByEmployeeId(String employeeId);

    Optional<Ticket> findByTicketId(String ticketId);

    @Query(value = "SELECT ticket_id FROM ticket WHERE ticket_id LIKE CONCAT('TICKET-', :year, '-%') ORDER BY ticket_id DESC LIMIT 1", nativeQuery = true)
    String findMaxTicketIdByYear(@Param("year") int year);

    List<Ticket> findByEmployeeIdIn(List<String> employeeIds);
}
