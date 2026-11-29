package com.eventticketing.event.repository;

import com.eventticketing.event.model.Event;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, UUID> {

    List<Event> findByOwnerIdOrderByStartsAtAsc(UUID ownerId);
}
