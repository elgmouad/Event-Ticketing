package com.eventticketing.booking.service;

/** A request that cannot be accepted. The kind decides the response. */
public class BookingProblem extends RuntimeException {

    public enum Kind {
        EVENT_NOT_FOUND(404, "event-not-found", "Event not found", "This event cannot be booked."),
        BOOKING_NOT_FOUND(404, "booking-not-found", "Booking not found", "This booking does not exist."),
        SALES_CLOSED(409, "sales-closed", "Booking closed", "Tickets can no longer be booked for this event."),
        INSUFFICIENT_STOCK(409, "insufficient-stock", "Not enough tickets",
                "There are not enough tickets left in this category."),
        ACTIVE_HOLD_EXISTS(409, "active-hold", "Active hold",
                "You already have tickets on hold. Complete or cancel that booking first."),
        CANNOT_CONFIRM(409, "cannot-confirm", "Booking not confirmed",
                "Only tickets that are still on hold can be confirmed."),
        PAYMENT_NOT_AVAILABLE(409, "payment-not-available", "Payment not available",
                "Online payment is not available yet. Only free bookings can be confirmed."),
        CANNOT_CANCEL(409, "cannot-cancel", "Booking not cancelled", "This booking can no longer be cancelled."),
        EVENT_STARTED(409, "event-started", "Booking not cancelled",
                "A booking cannot be cancelled after the event has started."),
        CONCURRENT_CHANGE(409, "concurrent-change", "Booking changed",
                "The booking changed at the same moment. Load it again."),
        IDEMPOTENCY_KEY_REUSED(409, "idempotency-key-reused", "Idempotency key reused",
                "This idempotency key was already used for a different request."),
        EVENT_DATA_UNAVAILABLE(503, "event-data-unavailable", "Service unavailable",
                "The event cannot be checked at the moment. Try again later.");

        private final int status;
        private final String type;
        private final String title;
        private final String detail;

        Kind(int status, String type, String title, String detail) {
            this.status = status;
            this.type = type;
            this.title = title;
            this.detail = detail;
        }

        public int status() {
            return status;
        }

        public String type() {
            return type;
        }

        public String title() {
            return title;
        }

        public String detail() {
            return detail;
        }
    }

    private final Kind kind;

    public BookingProblem(Kind kind) {
        super(kind.detail());
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
