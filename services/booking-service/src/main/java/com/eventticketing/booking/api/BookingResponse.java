package com.eventticketing.booking.api;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingStatus;
import java.time.Instant;
import java.util.UUID;

public record BookingResponse(UUID id, BookingStatus status, UUID eventId, String eventTitle, String categoryName,
        int quantity, String totalAmount, String currency, Instant expiresAt, Instant createdAt) {

    static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.id(), booking.status(), booking.eventId(), booking.eventTitle(),
                booking.categoryName(), booking.quantity(), booking.totalAmount().toPlainString(),
                booking.currency(), booking.expiresAt(), booking.createdAt());
    }
}
