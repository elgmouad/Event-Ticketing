package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.repository.BookingViewRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** BR-02: a hold that is not completed in time expires. */
@Service
public class HoldExpiryService {

    private static final Logger LOG = LoggerFactory.getLogger(HoldExpiryService.class);
    private static final int BATCH_SIZE = 100;

    private final BookingViewRepository bookings;
    private final BookingTransitions transitions;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public HoldExpiryService(BookingViewRepository bookings, BookingTransitions transitions,
            TransactionTemplate transaction, Clock clock) {
        this.bookings = bookings;
        this.transitions = transitions;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** Safe to run several times, also at the same time in several instances. */
    public void expireOverdueHolds() {
        for (UUID bookingId : bookings.overdueHolds(clock.instant(), BATCH_SIZE)) {
            try {
                expire(bookingId);
            } catch (RuntimeException exception) {
                // One failing booking must not block the others. It is tried again at the next run.
                LOG.error("Booking {} could not be expired", bookingId, exception);
            }
        }
    }

    /** A customer must not wait for the next run to book again after the end of a hold. */
    public void expireOverdueHoldOf(UUID customerId) {
        bookings.overdueHoldOf(customerId, clock.instant()).ifPresent(this::expire);
    }

    /** One transaction for each booking. */
    private void expire(UUID bookingId) {
        try {
            transaction.executeWithoutResult(status -> {
                Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
                bookings.find(bookingId)
                        .filter(booking -> booking.isOverdue(now))
                        .ifPresent((Booking booking) ->
                                transitions.apply(booking, new BookingEvent.HoldExpired(bookingId, now)));
            });
        } catch (DuplicateKeyException exception) {
            LOG.debug("Booking {} was changed by another transaction", bookingId, exception);
        }
    }
}
