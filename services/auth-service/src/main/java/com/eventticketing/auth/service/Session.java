package com.eventticketing.auth.service;

/** Tokens returned after a sign in or a refresh. */
public record Session(String accessToken, String refreshToken) {

    @Override
    public String toString() {
        return "Session[tokens hidden]";
    }
}
