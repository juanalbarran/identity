package com.jarsolutions.identity.directory.application.port.out;

import java.util.Optional;

import com.jarsolutions.identity.directory.domain.tenant.TenantAdministrator;

public interface LoadTenantAdministratorPort {

    /** {@code username} must already be normalized to lowercase. */
    Optional<TenantAdministrator> findByUsername(String username);

    /** {@code username} must already be normalized to lowercase. */
    boolean existsByUsername(String username);
}
