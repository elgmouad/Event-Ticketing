package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.model.BookingStatus;
import com.eventticketing.booking.repository.BookingEventStore;
import com.eventticketing.booking.repository.BookingViewRepository;
import com.eventticketing.booking.repository.InventoryRepository;
import com.eventticketing.booking.repository.OutboxRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The only way to change an existing booking. */
@Component
public class BookingTransitions {

    private final BookingEventStore eventStore;
    private final BookingViewRepository bookings;
    private final InventoryRepository inventory;
    private final OutboxRepository outbox;

    public BookingTransitions(BookingEventStore eventStore, BookingViewRepository bookings,
            InventoryRepository inventory, OutboxRepository outbox) {
        this.eventStore = eventStore;
        this.bookings = bookings;
        this.inventory = inventory;
        this.outbox = outbox;
    }

    /**
     * Adds an event to the history of a booking, inside the transaction of the caller. When another transaction
     * changed the booking first, appending fails with a duplicate key error and nothing is saved. This is how
     * tickets are never released twice.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Booking apply(Booking current, BookingEvent event) {
        Booking next = current.apply(event);
        // First, so that a conflict is detected before anything else changes.
        eventStore.append(next.version(), event);
        bookings.update(next);
        if (next.status() == BookingStatus.EXPIRED || next.status() == BookingStatus.CANCELLED) {
            inventory.release(next.categoryId(), next.quantity());
        }
        outbox.add(event);
        return next;
    }
}
