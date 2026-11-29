package com.eventticketing.event.service;

public class OutdatedVersionException extends RuntimeException {

    public OutdatedVersionException() {
        super("The event was changed in the meantime. Load it again before saving.");
    }
}
