package com.eventticketing.event.api;

import com.eventticketing.event.model.Event;
import com.eventticketing.event.model.EventStatus;
import com.eventticketing.event.model.EventType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The owner is not part of the response: visitors do not need account identifiers. */
public record EventResponse(UUID id, EventStatus status, long version, String title, String description,
        EventType type, String venue, Instant startsAt, List<Category> ticketCategories) {

    /** The price is a text, so that no client reads money as a floating point number. */
    public record Category(UUID id, String name, String price, String currency, int capacity) {
    }

    static EventResponse from(Event event) {
        return new EventResponse(event.getId(), event.getStatus(), event.getVersion(), event.getTitle(),
                event.getDescription(), event.getType(), event.getVenue(), event.getStartsAt(),
                event.getCategories().stream()
                        .map(category -> new Category(category.getId(), category.getName(),
                                category.getPrice().toPlainString(), category.getCurrency(), category.getCapacity()))
                        .toList());
    }
}
