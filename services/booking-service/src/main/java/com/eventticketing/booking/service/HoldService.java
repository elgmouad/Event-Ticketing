package com.eventticketing.booking.service;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.repository.BookingEventStore;
import com.eventticketing.booking.repository.BookingViewRepository;
import com.eventticketing.booking.repository.IdempotencyRepository;
import com.eventticketing.booking.repository.InventoryRepository;
import com.eventticketing.booking.repository.OutboxRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HoldService {

    private final InventoryService inventoryService;
    private final InventoryRepository inventory;
    private final BookingEventStore eventStore;
    private final BookingViewRepository bookings;
    private final IdempotencyRepository idempotencyKeys;
    private final OutboxRepository outbox;
    private final TransactionTemplate transaction;
    private final HoldExpiryService expiry;
    private final Clock clock;
    private final Duration holdDuration;

    public HoldService(InventoryService inventoryService, InventoryRepository inventory, BookingEventStore eventStore,
            BookingViewRepository bookings, IdempotencyRepository idempotencyKeys, OutboxRepository outbox,
            TransactionTemplate transaction, HoldExpiryService expiry, Clock clock,
            @Value("${booking.hold-duration}") Duration holdDuration) {
        this.inventoryService = inventoryService;
        this.inventory = inventory;
        this.eventStore = eventStore;
        this.bookings = bookings;
        this.idempotencyKeys = idempotencyKeys;
        this.outbox = outbox;
        this.transaction = transaction;
        this.expiry = expiry;
        this.clock = clock;
        this.holdDuration = holdDuration;
    }

    public Booking hold(UUID customerId, String idempotencyKey, UUID eventId, UUID categoryId, int quantity) {
        String requestValue = "hold:" + eventId + ":" + categoryId + ":" + quantity;
        // A repeated request gets the first result, even if the stock or the event changed since then.
        Optional<Booking> repeated = original(customerId, idempotencyKey, requestValue);
        if (repeated.isPresent()) {
            return repeated.get();
        }
        expiry.expireOverdueHoldOf(customerId);
        // Only an unknown category needs event-service: booking keeps working while that service is down.
        if (inventory.find(eventId, categoryId).isEmpty()) {
            try {
                inventoryService.synchronize(eventId);
            } catch (EventDirectory.UnavailableException exception) {
                throw new BookingProblem(BookingProblem.Kind.EVENT_DATA_UNAVAILABLE);
            }
        }
        // Stock, history, read model, idempotency key and outbox are saved together or not at all.
        return transaction.execute(status -> create(customerId, idempotencyKey, requestValue, eventId, categoryId,
                quantity));
    }

    private Booking create(UUID customerId, String idempotencyKey, String requestValue, UUID eventId,
            UUID categoryId, int quantity) {
        // The database keeps microseconds.
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        UUID bookingId = UUID.randomUUID();
        if (!idempotencyKeys.claim(customerId, idempotencyKey, requestValue, bookingId, now)) {
            return original(customerId, idempotencyKey, requestValue).orElseThrow();
        }
        InventoryRepository.Stock stock = inventory.find(eventId, categoryId)
                .orElseThrow(() -> new BookingProblem(BookingProblem.Kind.EVENT_NOT_FOUND));
        // BR-10: only published events that have not started.
        if (!"PUBLISHED".equals(stock.eventStatus()) || !stock.eventStartsAt().isAfter(now)) {
            throw new BookingProblem(BookingProblem.Kind.SALES_CLOSED);
        }
        if (!inventory.reserve(categoryId, quantity)) {
            throw new BookingProblem(BookingProblem.Kind.INSUFFICIENT_STOCK);
        }
        BookingEvent.TicketsHeld held = new BookingEvent.TicketsHeld(bookingId, customerId, eventId, categoryId,
                stock.eventTitle(), stock.name(), quantity, stock.price(), stock.currency(), now.plus(holdDuration),
                now);
        Booking booking = Booking.start(held);
        eventStore.append(booking.version(), held);
        try {
            bookings.insert(booking);
        } catch (DuplicateKeyException exception) {
            throw new BookingProblem(BookingProblem.Kind.ACTIVE_HOLD_EXISTS);
        }
        outbox.add(held);
        return booking;
    }

    private Optional<Booking> original(UUID customerId, String idempotencyKey, String requestValue) {
        return idempotencyKeys.find(customerId, idempotencyKey).map(entry -> {
            if (!entry.requestValue().equals(requestValue)) {
                throw new BookingProblem(BookingProblem.Kind.IDEMPOTENCY_KEY_REUSED);
            }
            return bookings.findOwned(entry.bookingId(), customerId).orElseThrow();
        });
    }
}
