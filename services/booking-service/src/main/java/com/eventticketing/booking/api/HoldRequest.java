package com.eventticketing.booking.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** BR-03: one category and 1 to 4 tickets. */
public record HoldRequest(
        @NotNull UUID eventId,
        @NotNull UUID categoryId,
        @NotNull @Min(1) @Max(4) Integer quantity) {
}
