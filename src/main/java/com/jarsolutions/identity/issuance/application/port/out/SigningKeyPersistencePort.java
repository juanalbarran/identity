package com.jarsolutions.identity.issuance.application.port.out;

import java.util.List;
import java.util.Optional;

import com.jarsolutions.identity.issuance.domain.signingkey.SigningKey;

public interface SigningKeyPersistencePort {

    Optional<SigningKey> findActive();

    /** The active and retired keys, the ones published in the JSON Web Key Set (JWKS). */
    List<SigningKey> findPublished();

    void save(SigningKey key);
}
