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
