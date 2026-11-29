package com.eventticketing.booking.api;

import com.eventticketing.booking.repository.InventoryRepository;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(UUID eventId, List<Category> categories) {

    public record Category(UUID categoryId, int available) {
    }

    static AvailabilityResponse from(UUID eventId, List<InventoryRepository.Stock> stock) {
        return new AvailabilityResponse(eventId, stock.stream()
                .map(category -> new Category(category.categoryId(), category.available()))
                .toList());
    }
}
