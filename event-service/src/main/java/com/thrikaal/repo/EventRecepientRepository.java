package com.thrikaal.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.thrikaal.entity.Event;
import com.thrikaal.entity.EventRecipient;

import feign.Param;

public interface EventRecepientRepository extends JpaRepository<EventRecipient, Long> {

	List<EventRecipient> findByEmployeeId(String employeeId);

	@Modifying
	@Query("DELETE FROM EventRecipient er WHERE er.event.id = :eventId")
	void deleteByEventId(@Param("eventId") Long eventId);

	@Query("""
		       SELECT er, e
		       FROM EventRecipient er
		       JOIN er.event e
		       WHERE er.employeeId = :employeeId
		       ORDER BY er.assignedAt DESC
		       """)
		List<Object[]> findNotificationsByEmployeeId(@Param("employeeId") String employeeId);


    List<EventRecipient> findByEventId(Long id);

	void deleteAllByEvent(Event event);

}