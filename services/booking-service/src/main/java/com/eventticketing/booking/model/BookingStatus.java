package com.eventticketing.booking.model;

/** The states used so far. Payment will add the other states of the booking life cycle. */
public enum BookingStatus {
    HELD,
    CONFIRMED,
    CANCELLED,
    EXPIRED
}
