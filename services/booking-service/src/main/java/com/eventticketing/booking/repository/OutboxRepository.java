package com.eventticketing.booking.repository;

import com.eventticketing.booking.model.BookingEvent;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class OutboxRepository {

    private static final String BOOKING_TOPIC = "booking.events.v1";

    private final JdbcClient database;
    private final JsonMapper json;

    public OutboxRepository(JdbcClient database, JsonMapper json) {
        this.database = database;
        this.json = json;
    }

    public void add(BookingEvent event) {
        database.sql("""
                        insert into outbox_message (id, aggregate_id, topic, type, payload, created_at)
                        values (:id, :aggregateId, :topic, :type, :payload, :createdAt)
                        """)
                .param("id", UUID.randomUUID())
                .param("aggregateId", event.bookingId())
                .param("topic", BOOKING_TOPIC)
                .param("type", event.type())
                .param("payload", json.writeValueAsString(event))
                .param("createdAt", event.occurredAt().atOffset(ZoneOffset.UTC))
                .update();
    }
}
