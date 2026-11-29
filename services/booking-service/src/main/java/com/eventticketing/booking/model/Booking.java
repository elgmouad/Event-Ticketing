package com.eventticketing.booking.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The state of a booking, calculated from its history. It is immutable: applying an event returns a new state.
 */
public record Booking(UUID id, UUID customerId, UUID eventId, UUID categoryId, String eventTitle,
        String categoryName, int quantity, BigDecimal unitPrice, String currency, BookingStatus status,
        Instant expiresAt, Instant createdAt, int version) {

    public static Booking replay(List<BookingEvent> history) {
        if (history.isEmpty() || !(history.getFirst() instanceof BookingEvent.TicketsHeld first)) {
            throw new IllegalStateException("The history of a booking starts with TicketsHeld.");
        }
        Booking booking = start(first);
        for (BookingEvent event : history.subList(1, history.size())) {
            booking = booking.apply(event);
        }
        return booking;
    }

    public static Booking start(BookingEvent.TicketsHeld held) {
        return new Booking(held.bookingId(), held.customerId(), held.eventId(), held.categoryId(),
                held.eventTitle(), held.categoryName(), held.quantity(), held.unitPrice(), held.currency(),
                BookingStatus.HELD, held.expiresAt(), held.occurredAt(), 1);
    }

    public Booking apply(BookingEvent event) {
        return switch (event) {
            case BookingEvent.BookingConfirmed ignored -> move(BookingStatus.CONFIRMED, BookingStatus.HELD);
            case BookingEvent.BookingCancelled ignored ->
                    move(BookingStatus.CANCELLED, BookingStatus.HELD, BookingStatus.CONFIRMED);
            case BookingEvent.HoldExpired ignored -> move(BookingStatus.EXPIRED, BookingStatus.HELD);
            case BookingEvent.TicketsHeld ignored ->
                    throw new IllegalStateException("TicketsHeld can only start a history.");
        };
    }

    public boolean isOverdue(Instant now) {
        return status == BookingStatus.HELD && !expiresAt.isAfter(now);
    }

    /** BR-08: a hold and a confirmed booking can be cancelled. */
    public boolean isCancellable() {
        return status == BookingStatus.HELD || status == BookingStatus.CONFIRMED;
    }

    public boolean isFree() {
        return totalAmount().signum() == 0;
    }

    private Booking move(BookingStatus to, BookingStatus... allowed) {
        if (!List.of(allowed).contains(status)) {
            throw new IllegalStateException("A booking in state " + status + " cannot become " + to + ".");
        }
        return new Booking(id, customerId, eventId, categoryId, eventTitle, categoryName, quantity, unitPrice,
                currency, to, expiresAt, createdAt, version + 1);
    }

    public BigDecimal totalAmount() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
