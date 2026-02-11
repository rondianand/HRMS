package com.thrikaal.repo;

import com.thrikaal.entity.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository extends JpaRepository<Event,Long> {

    //List<Event> findAllByOrderByStartDateDescStartTimeDesc();

    List<Event> findAllByOrderByCreatedAtDesc();
    
    List<Event> findByIdIn(List<Long> ids);
}
