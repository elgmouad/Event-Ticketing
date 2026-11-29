package com.eventticketing.auth.service;

import com.eventticketing.auth.model.RefreshToken;
import com.eventticketing.auth.model.UserAccount;
import com.eventticketing.auth.repository.RefreshTokenRepository;
import com.eventticketing.auth.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {

    private final UserAccountRepository accounts;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenService accessTokens;
    private final RandomTokens randomTokens;
    private final Clock clock;
    private final Duration refreshLifetime;
    /** Compared when the email is unknown, so that both failures take a similar time. */
    private final String unusedHash;

    public SessionService(UserAccountRepository accounts, RefreshTokenRepository refreshTokens,
            PasswordEncoder passwordEncoder, AccessTokenService accessTokens, RandomTokens randomTokens,
            Clock clock, @Value("${auth.refresh-token.lifetime}") Duration refreshLifetime) {
        this.accounts = accounts;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.randomTokens = randomTokens;
        this.clock = clock;
        this.refreshLifetime = refreshLifetime;
        this.unusedHash = passwordEncoder.encode(randomTokens.next());
    }

    @Transactional
    public Session signIn(String email, String password) {
        Optional<UserAccount> account = accounts.findByEmail(email.toLowerCase(Locale.ROOT));
        boolean withinLimit = password.getBytes(StandardCharsets.UTF_8).length <= 72;
        boolean matches = withinLimit && passwordEncoder.matches(password,
                account.map(UserAccount::getPasswordHash).orElse(unusedHash));
        if (account.isEmpty() || !matches) {
            throw new InvalidCredentialsException();
        }
        return open(account.get(), UUID.randomUUID());
    }

    /**
     * Replaces a refresh token. A token that was already replaced is a sign of theft, so the whole session is
     * revoked. That revocation must be kept although an exception is thrown.
     */
    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Session refresh(String refreshToken) {
        Instant now = clock.instant();
        RefreshToken current = refreshTokens.findByTokenHash(hash(refreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        if (current.isRevoked()) {
            refreshTokens.revokeFamily(current.getFamilyId(), now);
            throw new InvalidRefreshTokenException();
        }
        if (current.isExpiredAt(now)) {
            throw new InvalidRefreshTokenException();
        }
        current.revoke(now);
        UserAccount account = accounts.findById(current.getUserId()).orElseThrow(InvalidRefreshTokenException::new);
        return open(account, current.getFamilyId());
    }

    /** Safe to call with an unknown or already revoked token. */
    @Transactional
    public void signOut(String refreshToken) {
        refreshTokens.findByTokenHash(hash(refreshToken))
                .ifPresent(token -> refreshTokens.revokeFamily(token.getFamilyId(), clock.instant()));
    }

    public Duration refreshLifetime() {
        return refreshLifetime;
    }

    private Session open(UserAccount account, UUID familyId) {
        String refreshToken = randomTokens.next();
        Instant now = clock.instant();
        refreshTokens.save(new RefreshToken(account.getId(), familyId, hash(refreshToken), now,
                now.plus(refreshLifetime)));
        return new Session(accessTokens.issue(account), refreshToken);
    }

    /** A fast hash is enough here: the token is long and random, unlike a password. */
    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
