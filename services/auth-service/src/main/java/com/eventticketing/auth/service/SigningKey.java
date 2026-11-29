package com.eventticketing.auth.service;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** The RSA key that signs access tokens. Only auth-service knows the private part. */
@Component
public class SigningKey {

    private static final Logger LOG = LoggerFactory.getLogger(SigningKey.class);

    private final RSAKey key;

    public SigningKey(@Value("${auth.jwt.private-key}") String privateKey) {
        try {
            KeyPair pair = privateKey.isBlank() ? generate() : read(privateKey);
            key = new RSAKey.Builder((RSAPublicKey) pair.getPublic())
                    .privateKey((RSAPrivateKey) pair.getPrivate())
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .keyIDFromThumbprint()
                    .build();
        } catch (GeneralSecurityException | JOSEException exception) {
            throw new IllegalStateException("The token signing key cannot be loaded", exception);
        }
    }

    public RSAKey key() {
        return key;
    }

    private static KeyPair generate() throws GeneralSecurityException {
        LOG.warn("No signing key is configured: a temporary one is generated. "
                + "Access tokens become invalid when the service restarts.");
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static KeyPair read(String base64) throws GeneralSecurityException {
        KeyFactory factory = KeyFactory.getInstance("RSA");
        RSAPrivateCrtKey privateKey = (RSAPrivateCrtKey) factory.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getMimeDecoder().decode(base64)));
        RSAPublicKeySpec publicSpec = new RSAPublicKeySpec(privateKey.getModulus(), privateKey.getPublicExponent());
        return new KeyPair(factory.generatePublic(publicSpec), privateKey);
    }
}
