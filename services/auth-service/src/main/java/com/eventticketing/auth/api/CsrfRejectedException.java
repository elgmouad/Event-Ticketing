package com.eventticketing.auth.api;

class CsrfRejectedException extends RuntimeException {

    CsrfRejectedException() {
        super("The CSRF token is missing or does not match.");
    }
}
