package com.eventticketing.auth.api;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Double-submit check for the endpoints that use the refresh cookie: another site can make the browser send
 * cookies, but it cannot read them to fill in the header.
 */
final class CsrfGuard {

    private CsrfGuard() {
    }

    static void check(String cookie, String header) {
        if (cookie == null || cookie.isEmpty() || header == null
                || !MessageDigest.isEqual(cookie.getBytes(StandardCharsets.UTF_8),
                        header.getBytes(StandardCharsets.UTF_8))) {
            throw new CsrfRejectedException();
        }
    }
}
