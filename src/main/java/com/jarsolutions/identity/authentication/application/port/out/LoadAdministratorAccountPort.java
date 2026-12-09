package com.jarsolutions.identity.authentication.application.port.out;

import java.util.Optional;

import com.jarsolutions.identity.authentication.domain.AdministratorAccount;

/** Finds the administrator who is signing in to the admin console. */
public interface LoadAdministratorAccountPort {

    /** {@code username} must already be normalized to lowercase. */
    Optional<AdministratorAccount> findByUsername(String username);
}
