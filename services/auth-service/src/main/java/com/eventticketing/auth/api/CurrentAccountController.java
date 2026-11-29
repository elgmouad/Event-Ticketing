package com.eventticketing.auth.api;

import com.eventticketing.auth.repository.UserAccountRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class CurrentAccountController {

    private final UserAccountRepository accounts;

    public CurrentAccountController(UserAccountRepository accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/api/v1/auth/me")
    AccountResponse me(@AuthenticationPrincipal Jwt token) {
        return accounts.findById(UUID.fromString(token.getSubject()))
                .map(AccountResponse::from)
                // A valid token of an account that no longer exists.
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
