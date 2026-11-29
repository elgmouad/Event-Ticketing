package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.repository.BookingEventStore;
import com.eventticketing.booking.repository.BookingViewRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class BookingQueryService {

    private static final int LIST_SIZE = 100;

    private final BookingViewRepository bookings;
    private final BookingEventStore eventStore;

    public BookingQueryService(BookingViewRepository bookings, BookingEventStore eventStore) {
        this.bookings = bookings;
        this.eventStore = eventStore;
    }

    /** The most recent bookings of one customer. */
    public List<Booking> ownedBy(UUID customerId) {
        return bookings.latestOf(customerId, LIST_SIZE);
    }

    public Booking owned(UUID bookingId, UUID customerId) {
        return bookings.findOwned(bookingId, customerId)
                .orElseThrow(() -> new BookingProblem(BookingProblem.Kind.BOOKING_NOT_FOUND));
    }

    public List<BookingEvent> history(UUID bookingId, UUID customerId) {
        // The history has no owner column: ownership is checked first.
        owned(bookingId, customerId);
        return eventStore.history(bookingId);
    }
}
