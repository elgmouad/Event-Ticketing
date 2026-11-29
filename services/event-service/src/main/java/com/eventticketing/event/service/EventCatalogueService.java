package com.eventticketing.event.service;

import com.eventticketing.event.model.Event;
import com.eventticketing.event.model.EventStatus;
import com.eventticketing.event.model.EventType;
import com.eventticketing.event.repository.EventRepository;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventCatalogueService {

    private final EventRepository events;

    public EventCatalogueService(EventRepository events) {
        this.events = events;
    }

    /** Only published events are listed, the next one first. The type is optional. */
    @Transactional(readOnly = true)
    public Page<Event> published(String text, EventType type, int page, int size) {
        Set<EventType> types = type == null ? EnumSet.allOf(EventType.class) : EnumSet.of(type);
        // The identifier makes the order stable, so that an event cannot appear on two pages.
        PageRequest request = PageRequest.of(page, size, Sort.by("startsAt", "id"));
        return events.search(EventStatus.PUBLISHED, types, pattern(text), request);
    }

    static String pattern(String text) {
        String escaped = text.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
