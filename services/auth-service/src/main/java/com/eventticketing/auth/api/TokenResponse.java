package com.eventticketing.auth.api;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
