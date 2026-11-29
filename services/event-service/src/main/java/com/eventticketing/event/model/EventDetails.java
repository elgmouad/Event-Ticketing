package com.eventticketing.event.model;

import java.time.Instant;

/** The descriptive data of an event. Description and venue may be missing while it is a draft. */
public record EventDetails(String title, String description, EventType type, String venue, Instant startsAt) {
}
