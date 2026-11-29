package com.eventticketing.booking.api;

import java.time.Instant;

/** One step of a booking. Only what the customer needs is shown, not the stored event. */
public record HistoryEntry(int version, String type, Instant occurredAt) {
}
