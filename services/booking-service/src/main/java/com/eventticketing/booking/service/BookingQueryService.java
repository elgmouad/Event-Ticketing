package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.repository.BookingViewRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class BookingQueryService {

    private final BookingViewRepository bookings;

    public BookingQueryService(BookingViewRepository bookings) {
        this.bookings = bookings;
    }

    public Booking owned(UUID bookingId, UUID customerId) {
        return bookings.findOwned(bookingId, customerId)
                .orElseThrow(() -> new BookingProblem(BookingProblem.Kind.BOOKING_NOT_FOUND));
    }
}
