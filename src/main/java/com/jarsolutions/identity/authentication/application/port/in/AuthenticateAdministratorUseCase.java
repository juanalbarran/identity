package com.jarsolutions.identity.authentication.application.port.in;

import java.util.Optional;

import com.jarsolutions.identity.authentication.domain.SignedInAdministrator;

public interface AuthenticateAdministratorUseCase {

    /**
     * Verifies an administrator's credentials. Empty for an unknown username, a wrong
     * password, or a disabled administrator, without telling them apart.
     */
    Optional<SignedInAdministrator> authenticate(String username, String password);
}
