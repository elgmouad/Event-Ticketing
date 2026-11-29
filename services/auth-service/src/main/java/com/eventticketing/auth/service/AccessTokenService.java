package com.eventticketing.auth.service;

import com.eventticketing.auth.model.UserAccount;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class AccessTokenService {

    /** Issuer and audience that every service checks before trusting a token. */
    public static final String ISSUER = "event-ticketing-auth";
    public static final String AUDIENCE = "event-ticketing";

    private final JwtEncoder encoder;
    private final SigningKey signingKey;
    private final Clock clock;
    private final Duration lifetime;

    public AccessTokenService(JwtEncoder encoder, SigningKey signingKey, Clock clock,
            @Value("${auth.jwt.access-token-lifetime}") Duration lifetime) {
        this.encoder = encoder;
        this.signingKey = signingKey;
        this.clock = clock;
        this.lifetime = lifetime;
    }

    public String issue(UserAccount account) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .audience(List.of(AUDIENCE))
                .subject(account.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .id(UUID.randomUUID().toString())
                .claim("roles", account.getRoles().stream().map(Enum::name).sorted().toList())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(signingKey.key().getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Duration lifetime() {
        return lifetime;
    }
}
