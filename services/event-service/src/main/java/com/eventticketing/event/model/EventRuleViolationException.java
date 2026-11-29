package com.eventticketing.event.model;

/** A change that the state of the event or a business rule does not allow. */
public class EventRuleViolationException extends RuntimeException {

    public EventRuleViolationException(String message) {
        super(message);
    }
}
