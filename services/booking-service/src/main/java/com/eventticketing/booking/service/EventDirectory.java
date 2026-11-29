package com.eventticketing.booking.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Reads event data from its owner. */
public interface EventDirectory {

    record EventData(UUID id, String status, String title, Instant startsAt, List<CategoryData> ticketCategories) {
    }

    record CategoryData(UUID id, String name, BigDecimal price, String currency, int capacity) {
    }

    /**
     * Returns the event if the public can see it.
     *
     * @throws UnavailableException when no reliable answer can be obtained
     */
    Optional<EventData> find(UUID eventId);

    class UnavailableException extends RuntimeException {

        public UnavailableException(Throwable cause) {
            super("event-service cannot be reached", cause);
        }
    }
}
