package com.jarsolutions.identity.issuance.domain.signingkey;

import java.time.Instant;

/**
 * A key pair that signs tokens. The private key is kept encrypted; only the active key
 * signs, and retired keys are still published so tokens they signed can be verified.
 *
 * @param publicKey the public key as a JSON Web Key (JWK)
 * @param privateKeyEncrypted the private key as a JSON Web Key (JWK), encrypted
 */
public record SigningKey(
        String kid,
        String algorithm,
        String publicKey,
        String privateKeyEncrypted,
        SigningKeyStatus status,
        Instant createdAt) {
}
