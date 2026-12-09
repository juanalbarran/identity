package com.jarsolutions.identity.issuance.infrastructure.in.oauth2;

import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;

import com.jarsolutions.identity.issuance.application.port.in.GetSigningKeysQuery;
import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSelector;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

/**
 * The keys of {@code signing_keys} for the authorization server: the active key with
 * its private part, to sign, and the retired keys' public parts, to verify. Loaded once:
 * keys only change on startup until rotation exists.
 */
class SigningKeyJwkSource implements JWKSource<SecurityContext> {

    private final GetSigningKeysQuery signingKeys;
    private volatile Loaded loaded;

    SigningKeyJwkSource(GetSigningKeysQuery signingKeys) {
        this.signingKeys = signingKeys;
    }

    @Override
    public List<JWK> get(JWKSelector selector, SecurityContext context) {
        return selector.select(load().keys());
    }

    /** The key id of the active key, set in the header of every signed token. */
    String activeKid() {
        return load().activeKid();
    }

    private Loaded load() {
        Loaded current = loaded;
        if (current == null) {
            synchronized (this) {
                if (loaded == null) {
                    loaded = read();
                }
                current = loaded;
            }
        }
        return current;
    }

    private Loaded read() {
        try {
            KeyMaterial active = signingKeys.activeKey();
            List<JWK> keys = new ArrayList<>();
            keys.add(JWK.parse(active.privateKey()));
            for (String publicKey : signingKeys.publishedPublicKeys()) {
                JWK jwk = JWK.parse(publicKey);
                if (!active.kid().equals(jwk.getKeyID())) {
                    keys.add(jwk);
                }
            }
            return new Loaded(new JWKSet(keys), active.kid());
        } catch (ParseException e) {
            throw new IllegalStateException("A stored signing key is not a valid JSON Web Key (JWK)", e);
        }
    }

    private record Loaded(JWKSet keys, String activeKid) {
    }
}
