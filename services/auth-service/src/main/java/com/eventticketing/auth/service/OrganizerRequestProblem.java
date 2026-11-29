package com.eventticketing.auth.service;

/** A request or a decision that cannot be accepted. */
public class OrganizerRequestProblem extends RuntimeException {

    public enum Kind {
        ALREADY_ORGANIZER(409, "already-organizer", "This account already has the organizer role."),
        ALREADY_PENDING(409, "request-pending", "You already have a request waiting for review."),
        NOT_FOUND(404, "request-not-found", "This request does not exist."),
        ALREADY_PROCESSED(409, "request-processed", "This request was already processed.");

        private final int status;
        private final String type;
        private final String detail;

        Kind(int status, String type, String detail) {
            this.status = status;
            this.type = type;
            this.detail = detail;
        }

        public int status() {
            return status;
        }

        public String type() {
            return type;
        }
    }

    private final Kind kind;

    public OrganizerRequestProblem(Kind kind) {
        super(kind.detail);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
