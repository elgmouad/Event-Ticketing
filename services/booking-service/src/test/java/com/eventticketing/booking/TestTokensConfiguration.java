package com.eventticketing.booking;

import com.eventticketing.booking.api.SecurityConfiguration;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Signs test tokens with a temporary key, so that the tests do not need auth-service. */
@TestConfiguration(proxyBeanMethods = false)
public class TestTokensConfiguration {

    @Bean
    TestTokens testTokens() throws JOSEException {
        return new TestTokens(new RSAKeyGenerator(2048).keyID("test").generate());
    }

    /** Replaces the key download; the checks of the claims are the real ones. */
    @Bean
    @Primary
    JwtDecoder testJwtDecoder(TestTokens tokens) throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(tokens.key.toRSAPublicKey()).build();
        decoder.setJwtValidator(SecurityConfiguration.tokenValidator());
        return decoder;
    }

    public static class TestTokens {

        private final RSAKey key;

        TestTokens(RSAKey key) {
            this.key = key;
        }

        String of(UUID userId, String... roles) {
            Instant now = Instant.now();
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .issuer("event-ticketing-auth")
                    .audience(List.of("event-ticketing"))
                    .subject(userId.toString())
                    .issuedAt(now)
                    .expiresAt(now.plusSeconds(600))
                    .claim("roles", List.of(roles))
                    .build();
            NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableJWKSet<SecurityContext>(new JWKSet(key)));
            JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
            return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        }
    }
}
