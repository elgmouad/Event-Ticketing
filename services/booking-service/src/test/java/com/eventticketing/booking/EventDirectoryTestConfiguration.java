package com.eventticketing.booking;

import com.eventticketing.booking.service.EventDirectory;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces event-service with events held in memory. */
@TestConfiguration(proxyBeanMethods = false)
public class EventDirectoryTestConfiguration {

    @Bean
    @Primary
    StubEventDirectory stubEventDirectory() {
        return new StubEventDirectory();
    }

    static class StubEventDirectory implements EventDirectory {

        private final Map<UUID, EventData> events = new ConcurrentHashMap<>();
        private volatile boolean unreachable;

        @Override
        public Optional<EventData> find(UUID eventId) {
            if (unreachable) {
                throw new UnavailableException(null);
            }
            return Optional.ofNullable(events.get(eventId));
        }

        /** Adds a published event with one category that starts in thirty days. */
        EventData publish(int capacity, String price) {
            return put(UUID.randomUUID(), UUID.randomUUID(), capacity, price,
                    Instant.now().plus(30, ChronoUnit.DAYS));
        }

        EventData put(UUID eventId, UUID categoryId, int capacity, String price, Instant startsAt) {
            EventData event = new EventData(eventId, "PUBLISHED", "Cloud Day", startsAt,
                    List.of(new CategoryData(categoryId, "Standard", new BigDecimal(price), "EUR", capacity)));
            events.put(eventId, event);
            return event;
        }

        void setUnreachable(boolean value) {
            unreachable = value;
        }
    }
}
