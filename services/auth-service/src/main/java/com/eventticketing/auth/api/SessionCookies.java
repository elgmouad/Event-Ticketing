package com.eventticketing.auth.api;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Builds the cookies of a session. */
@Component
public class SessionCookies {

    static final String REFRESH = "refresh_token";
    /** The names that Angular uses by default. */
    static final String CSRF = "XSRF-TOKEN";
    static final String CSRF_HEADER = "X-XSRF-TOKEN";

    private final boolean secure;

    public SessionCookies(@Value("${auth.refresh-token.secure-cookie}") boolean secure) {
        this.secure = secure;
    }

    /** Scripts cannot read this cookie, and it is only sent to the authentication endpoints. */
    ResponseCookie refresh(String value, Duration maxAge) {
        return cookie(REFRESH, value, maxAge).httpOnly(true).path("/api/v1/auth").build();
    }

    /** The web application reads this cookie and repeats its value in a header. */
    ResponseCookie csrf(String value, Duration maxAge) {
        return cookie(CSRF, value, maxAge).httpOnly(false).path("/").build();
    }

    private ResponseCookie.ResponseCookieBuilder cookie(String name, String value, Duration maxAge) {
        return ResponseCookie.from(name, value).secure(secure).sameSite("Strict").maxAge(maxAge);
    }
}
