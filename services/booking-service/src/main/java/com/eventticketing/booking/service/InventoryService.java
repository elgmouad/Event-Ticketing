package com.eventticketing.booking.service;

import com.eventticketing.booking.repository.InventoryRepository;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Keeps the local copy of event data up to date. */
@Service
public class InventoryService {

    private static final Logger LOG = LoggerFactory.getLogger(InventoryService.class);

    private final EventDirectory events;
    private final InventoryRepository inventory;
    private final TransactionTemplate transaction;

    public InventoryService(EventDirectory events, InventoryRepository inventory, TransactionTemplate transaction) {
        this.events = events;
        this.inventory = inventory;
        this.transaction = transaction;
    }

    /** The remote call happens outside any database transaction, so that it never holds a lock. */
    public void synchronize(UUID eventId) {
        events.find(eventId).ifPresent(event -> transaction.executeWithoutResult(status -> {
            inventory.saveEvent(event.id(), event.title(), event.startsAt(), event.status());
            event.ticketCategories().forEach(category -> inventory.saveCategory(category.id(), event.id(),
                    category.name(), category.price(), category.currency(), category.capacity()));
        }));
    }

    /** The availability of a published event. The local copy is used when event-service cannot answer. */
    public List<InventoryRepository.Stock> availability(UUID eventId) {
        boolean unreachable = false;
        try {
            synchronize(eventId);
        } catch (EventDirectory.UnavailableException exception) {
            LOG.warn("Event data could not be refreshed", exception);
            unreachable = true;
        }
        List<InventoryRepository.Stock> stock = inventory.ofEvent(eventId);
        if (stock.isEmpty()) {
            throw new BookingProblem(unreachable
                    ? BookingProblem.Kind.EVENT_DATA_UNAVAILABLE
                    : BookingProblem.Kind.EVENT_NOT_FOUND);
        }
        return stock;
    }
}
