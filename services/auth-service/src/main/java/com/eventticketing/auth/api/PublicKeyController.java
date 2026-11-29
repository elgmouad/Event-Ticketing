package com.eventticketing.auth.api;

import com.eventticketing.auth.service.SigningKey;
import com.nimbusds.jose.jwk.JWKSet;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Publishes the public key. The gateway has no route to this path, so it stays on the private network. */
@RestController
public class PublicKeyController {

    private final SigningKey signingKey;

    public PublicKeyController(SigningKey signingKey) {
        this.signingKey = signingKey;
    }

    @GetMapping("/.well-known/jwks.json")
    Map<String, Object> keys() {
        // toJSONObject() leaves out every private part of the key.
        return new JWKSet(signingKey.key()).toJSONObject();
    }
}
