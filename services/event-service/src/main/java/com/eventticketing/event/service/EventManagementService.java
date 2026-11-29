package com.eventticketing.event.service;

import com.eventticketing.event.model.CategoryDetails;
import com.eventticketing.event.model.Event;
import com.eventticketing.event.model.EventDetails;
import com.eventticketing.event.model.EventStatus;
import com.eventticketing.event.repository.EventRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EventManagementService {

    private final EventRepository events;
    private final Clock clock;

    public EventManagementService(EventRepository events, Clock clock) {
        this.events = events;
        this.clock = clock;
    }

    public Event create(UUID ownerId, EventDetails details, List<CategoryDetails> categories) {
        return events.saveAndFlush(Event.draft(ownerId, details, categories, clock.instant()));
    }

    public Event update(UUID eventId, UUID userId, long expectedVersion, EventDetails details,
            List<CategoryDetails> categories) {
        Event event = ownedEvent(eventId, userId);
        if (event.getVersion() != expectedVersion) {
            throw new OutdatedVersionException();
        }
        event.change(details, categories, clock.instant());
        // Flushing here gives the response the new version and the identifiers of new categories. A concurrent
        // edit fails now with an optimistic locking error.
        events.flush();
        return event;
    }

    public Event publish(UUID eventId, UUID userId) {
        Event event = ownedEvent(eventId, userId);
        event.publish(clock.instant());
        events.flush();
        return event;
    }

    @Transactional(readOnly = true)
    public List<Event> eventsOf(UUID ownerId) {
        return events.findByOwnerIdOrderByStartsAtAsc(ownerId);
    }

    /** Published and cancelled events are public; a draft is visible to its owner only. */
    @Transactional(readOnly = true)
    public Event visibleEvent(UUID eventId, UUID userId) {
        return events.findById(eventId)
                .filter(event -> event.getStatus() != EventStatus.DRAFT
                        || userId != null && event.isOwnedBy(userId))
                .orElseThrow(EventNotFoundException::new);
    }

    private Event ownedEvent(UUID eventId, UUID userId) {
        return events.findById(eventId)
                .filter(event -> event.isOwnedBy(userId))
                .orElseThrow(EventNotFoundException::new);
    }
}
