package com.jarsolutions.identity.administrator.application.port.out;

import java.util.Optional;

import com.jarsolutions.identity.administrator.domain.TenantAdministrator;

public interface LoadTenantAdministratorPort {

    /** {@code username} must already be normalized to lowercase. */
    Optional<TenantAdministrator> findByUsername(String username);

    /** {@code username} must already be normalized to lowercase. */
    boolean existsByUsername(String username);
}
