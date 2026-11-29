package com.eventticketing.booking.repository;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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

    /** Writes a new state. Only the state and the version of a booking ever change. */
    public void update(Booking booking) {
        int changed = database.sql("""
                        update booking_view set status = :status, version = :version
                        where booking_id = :id and version = :version - 1
                        """)
                .param("status", booking.status().name())
                .param("version", booking.version())
                .param("id", booking.id())
                .update();
        if (changed != 1) {
            throw new IllegalStateException("The read model of booking " + booking.id() + " is out of step.");
        }
    }

    public Optional<Booking> find(UUID bookingId) {
        return database.sql("select * from booking_view where booking_id = :id")
                .param("id", bookingId)
                .query((row, number) -> map(row))
                .optional();
    }

    /** Held bookings whose time has ended, oldest first. */
    public List<UUID> overdueHolds(Instant now, int limit) {
        return database.sql("""
                        select booking_id from booking_view
                        where status = 'HELD' and expires_at <= :now
                        order by expires_at limit :limit
                        """)
                .param("now", now.atOffset(ZoneOffset.UTC))
                .param("limit", limit)
                .query(UUID.class)
                .list();
    }

    public Optional<UUID> overdueHoldOf(UUID customerId, Instant now) {
        return database.sql("""
                        select booking_id from booking_view
                        where customer_id = :customerId and status = 'HELD' and expires_at <= :now
                        """)
                .param("customerId", customerId)
                .param("now", now.atOffset(ZoneOffset.UTC))
                .query(UUID.class)
                .optional();
    }

    public List<Booking> latestOf(UUID customerId, int limit) {
        return database.sql("""
                        select * from booking_view where customer_id = :customerId
                        order by created_at desc, booking_id limit :limit
                        """)
                .param("customerId", customerId)
                .param("limit", limit)
                .query((row, number) -> map(row))
                .list();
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
