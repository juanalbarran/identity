package com.jarsolutions.identity.issuance.application.port.in;

import java.util.List;

import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;

public interface GetSigningKeysQuery {

    /** The active key, with its private part decrypted. */
    KeyMaterial activeKey();

    /** The public keys of the active and retired keys, as JSON Web Keys (JWKs). */
    List<String> publishedPublicKeys();
}
