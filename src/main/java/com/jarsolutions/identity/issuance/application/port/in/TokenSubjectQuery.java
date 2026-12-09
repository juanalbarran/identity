package com.jarsolutions.identity.issuance.application.port.in;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.issuance.domain.token.TokenSubject;

public interface TokenSubjectQuery {

    /**
     * The claims about a user for tokens issued to an application, or empty when the
     * user no longer exists, is disabled, or has lost access to the application.
     */
    Optional<TokenSubject> tokenSubject(UUID userId, UUID applicationId);
}
