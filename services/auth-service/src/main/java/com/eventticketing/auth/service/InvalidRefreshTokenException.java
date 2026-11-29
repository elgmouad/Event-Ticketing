package com.eventticketing.auth.service;

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("The session has ended. Sign in again.");
    }
}
