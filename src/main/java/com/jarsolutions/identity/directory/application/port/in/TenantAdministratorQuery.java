package com.jarsolutions.identity.directory.application.port.in;

import java.util.Optional;

/** Finds tenant administrators, for the admin console sign-in. */
public interface TenantAdministratorQuery {

    /** {@code username} must already be normalized to lowercase. */
    Optional<AdministratorView> findByUsername(String username);
}
