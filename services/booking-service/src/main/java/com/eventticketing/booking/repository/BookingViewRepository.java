package com.eventticketing.booking.repository;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The read model: the current state of each booking. */
@Repository
public class BookingViewRepository {

    private final JdbcClient database;

    public BookingViewRepository(JdbcClient database) {
        this.database = database;
    }

    /** Fails with a duplicate key error when the customer already has an active hold. */
    public void insert(Booking booking) {
        database.sql("""
                        insert into booking_view (booking_id, customer_id, event_id, category_id, event_title,
                            category_name, quantity, unit_price, currency, status, expires_at, created_at, version)
                        values (:id, :customerId, :eventId, :categoryId, :eventTitle, :categoryName, :quantity,
                            :unitPrice, :currency, :status, :expiresAt, :createdAt, :version)
                        """)
                .param("id", booking.id())
                .param("customerId", booking.customerId())
                .param("eventId", booking.eventId())
                .param("categoryId", booking.categoryId())
                .param("eventTitle", booking.eventTitle())
                .param("categoryName", booking.categoryName())
                .param("quantity", booking.quantity())
                .param("unitPrice", booking.unitPrice())
                .param("currency", booking.currency())
                .param("status", booking.status().name())
                .param("expiresAt", booking.expiresAt().atOffset(ZoneOffset.UTC))
                .param("createdAt", booking.createdAt().atOffset(ZoneOffset.UTC))
                .param("version", booking.version())
                .update();
    }

    /** The owner is part of the query, so the booking of another customer is simply not found. */
    public Optional<Booking> findOwned(UUID bookingId, UUID customerId) {
        return database.sql("select * from booking_view where booking_id = :id and customer_id = :customerId")
                .param("id", bookingId)
                .param("customerId", customerId)
                .query((row, number) -> map(row))
                .optional();
    }

    private static Booking map(ResultSet row) throws SQLException {
        return new Booking(row.getObject("booking_id", UUID.class), row.getObject("customer_id", UUID.class),
                row.getObject("event_id", UUID.class), row.getObject("category_id", UUID.class),
                row.getString("event_title"), row.getString("category_name"), row.getInt("quantity"),
                row.getBigDecimal("unit_price"), row.getString("currency"),
                BookingStatus.valueOf(row.getString("status")),
                row.getObject("expires_at", OffsetDateTime.class).toInstant(),
                row.getObject("created_at", OffsetDateTime.class).toInstant(), row.getInt("version"));
    }
}
