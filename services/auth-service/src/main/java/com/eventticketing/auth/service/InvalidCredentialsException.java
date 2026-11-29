package com.eventticketing.auth.service;

/** The message is the same for an unknown email and a wrong password. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("The email or the password is incorrect.");
    }
}
