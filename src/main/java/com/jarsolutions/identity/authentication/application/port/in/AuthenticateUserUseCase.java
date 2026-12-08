package com.jarsolutions.identity.authentication.application.port.in;

import com.jarsolutions.identity.authentication.domain.AuthenticationResult;

public interface AuthenticateUserUseCase {

    /**
     * Verifies a user's credentials within the tenant of the application identified by
     * {@code clientId}, and checks the user may sign in to that application.
     */
    AuthenticationResult authenticate(String clientId, String username, String password);
}
