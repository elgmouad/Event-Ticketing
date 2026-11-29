package com.eventticketing.booking.repository;

import com.eventticketing.booking.model.BookingEvent;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

/** Appends and reads booking events. It offers no way to change or delete one. */
@Repository
public class BookingEventStore {

    private static final Map<String, Class<? extends BookingEvent>> TYPES =
            Stream.of(BookingEvent.class.getPermittedSubclasses())
                    .<Class<? extends BookingEvent>>map(type -> type.asSubclass(BookingEvent.class))
                    .collect(Collectors.toMap(Class::getSimpleName, Function.identity()));

    private final JdbcClient database;
    private final JsonMapper json;

    public BookingEventStore(JdbcClient database, JsonMapper json) {
        this.database = database;
        this.json = json;
    }

    /** Fails with a duplicate key error when another transaction already added this version. */
    public void append(int version, BookingEvent event) {
        database.sql("""
                        insert into booking_event (booking_id, version, type, schema_version, payload, occurred_at)
                        values (:bookingId, :version, :type, :schemaVersion, :payload, :occurredAt)
                        """)
                .param("bookingId", event.bookingId())
                .param("version", version)
                .param("type", event.type())
                .param("schemaVersion", BookingEvent.SCHEMA_VERSION)
                .param("payload", json.writeValueAsString(event))
                .param("occurredAt", event.occurredAt().atOffset(ZoneOffset.UTC))
                .update();
    }

    public List<BookingEvent> history(UUID bookingId) {
        return database.sql("select type, payload from booking_event where booking_id = :id order by version")
                .param("id", bookingId)
                .query((row, number) -> read(row.getString("type"), row.getString("payload")))
                .list();
    }

    private BookingEvent read(String type, String payload) {
        Class<? extends BookingEvent> target = TYPES.get(type);
        if (target == null) {
            throw new IllegalStateException("Unknown booking event type: " + type);
        }
        return json.readValue(payload, target);
    }
}
