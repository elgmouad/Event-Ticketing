package com.eventticketing.event.repository;

import com.eventticketing.event.model.Event;
import com.eventticketing.event.model.EventStatus;
import com.eventticketing.event.model.EventType;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, UUID> {

    List<Event> findByOwnerIdOrderByStartsAtAsc(UUID ownerId);

    /** The pattern is matched against the title and the venue; "!" escapes the wildcards typed by a user. */
    @Query("""
            select e from Event e
            where e.status = :status
              and e.type in :types
              and (lower(e.title) like :pattern escape '!' or lower(coalesce(e.venue, '')) like :pattern escape '!')
            """)
    Page<Event> search(@Param("status") EventStatus status, @Param("types") Collection<EventType> types,
            @Param("pattern") String pattern, Pageable page);
}
