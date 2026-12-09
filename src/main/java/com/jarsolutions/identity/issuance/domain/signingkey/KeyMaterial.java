package com.jarsolutions.identity.issuance.domain.signingkey;

/**
 * A freshly generated or decrypted key pair, in plain form. Never stored as is.
 *
 * @param publicKey the public key as a JSON Web Key (JWK)
 * @param privateKey the full key pair as a JSON Web Key (JWK), including the private part
 */
public record KeyMaterial(String kid, String algorithm, String publicKey, String privateKey) {

    @Override
    public String toString() {
        return "KeyMaterial[kid=" + kid + ", algorithm=" + algorithm + "]";
    }
}
