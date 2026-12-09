package com.jarsolutions.identity.issuance.infrastructure.out.crypto;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.issuance.application.port.out.KeyPairGeneratorPort;
import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;

/** RSA 2048-bit keys for {@code RS256}, the algorithm most client libraries support. */
@Component
class RsaKeyPairGenerator implements KeyPairGeneratorPort {

    @Override
    public KeyMaterial generate() {
        try {
            RSAKey key = new RSAKeyGenerator(2048)
                    .keyID(UUID.randomUUID().toString())
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .generate();
            return new KeyMaterial(
                    key.getKeyID(),
                    JWSAlgorithm.RS256.getName(),
                    key.toPublicJWK().toJSONString(),
                    key.toJSONString());
        } catch (JOSEException e) {
            throw new IllegalStateException("Could not generate a signing key", e);
        }
    }
}
