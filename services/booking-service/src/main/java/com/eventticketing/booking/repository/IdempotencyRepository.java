package com.eventticketing.booking.repository;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class IdempotencyRepository {

    public record Entry(String requestValue, UUID bookingId) {
    }

    private final JdbcClient database;

    public IdempotencyRepository(JdbcClient database) {
        this.database = database;
    }

    /**
     * Returns false when the key is already used. While another transaction is using the same key, this waits
     * until that transaction ends.
     */
    public boolean claim(UUID customerId, String key, String requestValue, UUID bookingId, Instant now) {
        return database.sql("""
                        insert into idempotency_key (customer_id, request_key, request_value, booking_id, created_at)
                        values (:customerId, :key, :value, :bookingId, :now)
                        on conflict (customer_id, request_key) do nothing
                        """)
                .param("customerId", customerId)
                .param("key", key)
                .param("value", requestValue)
                .param("bookingId", bookingId)
                .param("now", now.atOffset(ZoneOffset.UTC))
                .update() == 1;
    }

    public Optional<Entry> find(UUID customerId, String key) {
        return database.sql("""
                        select request_value, booking_id from idempotency_key
                        where customer_id = :customerId and request_key = :key
                        """)
                .param("customerId", customerId)
                .param("key", key)
                .query((row, number) -> new Entry(row.getString("request_value"),
                        row.getObject("booking_id", UUID.class)))
                .optional();
    }
}
