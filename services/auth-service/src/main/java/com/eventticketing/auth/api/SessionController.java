package com.eventticketing.auth.api;

import com.eventticketing.auth.service.AccessTokenService;
import com.eventticketing.auth.service.InvalidRefreshTokenException;
import com.eventticketing.auth.service.RandomTokens;
import com.eventticketing.auth.service.Session;
import com.eventticketing.auth.service.SessionService;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class SessionController {

    private final SessionService sessions;
    private final AccessTokenService accessTokens;
    private final SessionCookies cookies;
    private final RandomTokens randomTokens;

    public SessionController(SessionService sessions, AccessTokenService accessTokens, SessionCookies cookies,
            RandomTokens randomTokens) {
        this.sessions = sessions;
        this.accessTokens = accessTokens;
        this.cookies = cookies;
        this.randomTokens = randomTokens;
    }

    @PostMapping("/login")
    ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return respond(sessions.signIn(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = SessionCookies.REFRESH, required = false) String refreshToken,
            @CookieValue(name = SessionCookies.CSRF, required = false) String csrfCookie,
            @RequestHeader(name = SessionCookies.CSRF_HEADER, required = false) String csrfHeader) {
        CsrfGuard.check(csrfCookie, csrfHeader);
        if (refreshToken == null) {
            throw new InvalidRefreshTokenException();
        }
        return respond(sessions.refresh(refreshToken));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(
            @CookieValue(name = SessionCookies.REFRESH, required = false) String refreshToken,
            @CookieValue(name = SessionCookies.CSRF, required = false) String csrfCookie,
            @RequestHeader(name = SessionCookies.CSRF_HEADER, required = false) String csrfHeader) {
        CsrfGuard.check(csrfCookie, csrfHeader);
        if (refreshToken != null) {
            sessions.signOut(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.refresh("", Duration.ZERO).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.csrf("", Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<TokenResponse> respond(Session session) {
        Duration lifetime = sessions.refreshLifetime();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.refresh(session.refreshToken(), lifetime).toString())
                .header(HttpHeaders.SET_COOKIE, cookies.csrf(randomTokens.next(), lifetime).toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new TokenResponse(session.accessToken(), "Bearer", accessTokens.lifetime().toSeconds()));
    }
}
