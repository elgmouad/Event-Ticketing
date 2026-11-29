package com.eventticketing.event.model;

import java.math.BigDecimal;
import java.util.UUID;

/** The wanted state of one ticket category. The identifier is null for a new category. */
public record CategoryDetails(UUID id, String name, BigDecimal price, String currency, int capacity) {
}
