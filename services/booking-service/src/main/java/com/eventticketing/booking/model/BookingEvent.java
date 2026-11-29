package com.eventticketing.booking.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Something that happened to a booking. Events are facts: they are never changed after they are stored. */
public sealed interface BookingEvent {

    /** Version of the stored format, so that old events can still be read after a change. */
    int SCHEMA_VERSION = 1;

    UUID bookingId();

    Instant occurredAt();

    default String type() {
        return getClass().getSimpleName();
    }

    /** The price is copied here, so that a later price change does not affect the booking (BR-05). */
    record TicketsHeld(UUID bookingId, UUID customerId, UUID eventId, UUID categoryId, String eventTitle,
            String categoryName, int quantity, BigDecimal unitPrice, String currency, Instant expiresAt,
            Instant occurredAt) implements BookingEvent {
    }

    record BookingConfirmed(UUID bookingId, Instant occurredAt) implements BookingEvent {
    }

    record BookingCancelled(UUID bookingId, Instant occurredAt) implements BookingEvent {
    }

    /** The booking was not completed in time. Its tickets are free again. */
    record HoldExpired(UUID bookingId, Instant occurredAt) implements BookingEvent {
    }
}
