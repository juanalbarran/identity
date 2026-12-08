package com.jarsolutions.identity.authentication.application.port.in;

import java.util.Optional;
import java.util.UUID;

public interface SignInSessionQuery {

    /**
     * Whether a user session started for one application may sign in to another
     * without asking for credentials again: same tenant, the user is still enabled and
     * has access, and either it is the same application or both take part in Single
     * Sign-On (SSO).
     *
     * @param signedInForClientId the client id the session signed in for, if known
     */
    boolean canReuseSession(UUID userId, Optional<String> signedInForClientId, String requestedClientId);

    /** The name of the application shown on the login page. */
    Optional<String> applicationName(String clientId);
}
