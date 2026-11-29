package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.model.BookingStatus;
import com.eventticketing.booking.repository.BookingViewRepository;
import com.eventticketing.booking.repository.IdempotencyRepository;
import com.eventticketing.booking.repository.InventoryRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Checkout and cancellation of an existing booking. */
@Service
public class BookingCommandService {

    private static final Logger LOG = LoggerFactory.getLogger(BookingCommandService.class);

    private final BookingQueryService queries;
    private final BookingViewRepository bookings;
    private final BookingTransitions transitions;
    private final IdempotencyRepository idempotencyKeys;
    private final InventoryService inventoryService;
    private final InventoryRepository inventory;
    private final HoldExpiryService expiry;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public BookingCommandService(BookingQueryService queries, BookingViewRepository bookings,
            BookingTransitions transitions, IdempotencyRepository idempotencyKeys, InventoryService inventoryService,
            InventoryRepository inventory, HoldExpiryService expiry, TransactionTemplate transaction, Clock clock) {
        this.queries = queries;
        this.bookings = bookings;
        this.transitions = transitions;
        this.idempotencyKeys = idempotencyKeys;
        this.inventoryService = inventoryService;
        this.inventory = inventory;
        this.expiry = expiry;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** BR-06: a free booking is confirmed without a payment. */
    public Booking checkout(UUID customerId, UUID bookingId, String idempotencyKey) {
        String requestValue = "checkout:" + bookingId;
        Optional<Booking> repeated = original(customerId, idempotencyKey, requestValue);
        if (repeated.isPresent()) {
            return repeated.get();
        }
        prepare(customerId, bookingId);
        return unlessChanged(() -> transaction.execute(status -> {
            Instant now = now();
            if (!idempotencyKeys.claim(customerId, idempotencyKey, requestValue, bookingId, now)) {
                return original(customerId, idempotencyKey, requestValue).orElseThrow();
            }
            Booking booking = queries.owned(bookingId, customerId);
            if (booking.status() != BookingStatus.HELD || booking.isOverdue(now)) {
                throw new BookingProblem(BookingProblem.Kind.CANNOT_CONFIRM);
            }
            if (eventHasStarted(booking, now)) {
                throw new BookingProblem(BookingProblem.Kind.SALES_CLOSED);
            }
            if (!booking.isFree()) {
                throw new BookingProblem(BookingProblem.Kind.PAYMENT_NOT_AVAILABLE);
            }
            return transitions.apply(booking, new BookingEvent.BookingConfirmed(bookingId, now));
        }));
    }

    public Booking cancel(UUID customerId, UUID bookingId) {
        prepare(customerId, bookingId);
        return unlessChanged(() -> transaction.execute(status -> {
            Instant now = now();
            Booking booking = queries.owned(bookingId, customerId);
            if (!booking.isCancellable() || booking.isOverdue(now)) {
                throw new BookingProblem(BookingProblem.Kind.CANNOT_CANCEL);
            }
            if (eventHasStarted(booking, now)) {
                throw new BookingProblem(BookingProblem.Kind.EVENT_STARTED);
            }
            return transitions.apply(booking, new BookingEvent.BookingCancelled(bookingId, now));
        }));
    }

    /** Work done before the transaction of a command. */
    private void prepare(UUID customerId, UUID bookingId) {
        // First check the owner: nothing happens for the booking of somebody else.
        Booking booking = queries.owned(bookingId, customerId);
        expiry.expireOverdueHoldOf(customerId);
        try {
            // The organizer may have moved the event.
            inventoryService.synchronize(booking.eventId());
        } catch (EventDirectory.UnavailableException exception) {
            LOG.warn("Event data could not be refreshed, the local copy is used", exception);
        }
    }

    private boolean eventHasStarted(Booking booking, Instant now) {
        return !inventory.find(booking.eventId(), booking.categoryId())
                .orElseThrow()
                .eventStartsAt()
                .isAfter(now);
    }

    /** Another transaction added the same version to the history first, so this command saved nothing. */
    private static Booking unlessChanged(Supplier<Booking> command) {
        try {
            return command.get();
        } catch (DuplicateKeyException exception) {
            throw new BookingProblem(BookingProblem.Kind.CONCURRENT_CHANGE);
        }
    }

    private Optional<Booking> original(UUID customerId, String idempotencyKey, String requestValue) {
        return idempotencyKeys.find(customerId, idempotencyKey).map(entry -> {
            if (!entry.requestValue().equals(requestValue)) {
                throw new BookingProblem(BookingProblem.Kind.IDEMPOTENCY_KEY_REUSED);
            }
            return queries.owned(entry.bookingId(), customerId);
        });
    }

    private Instant now() {
        // The database keeps microseconds.
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }
}
