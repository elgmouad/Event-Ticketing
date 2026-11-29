package com.eventticketing.event.service;

/** Also used for an event of another user, so that its existence is not revealed. */
public class EventNotFoundException extends RuntimeException {

    public EventNotFoundException() {
        super("This event does not exist.");
    }
}
