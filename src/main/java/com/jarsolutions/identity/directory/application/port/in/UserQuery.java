package com.jarsolutions.identity.directory.application.port.in;

import java.util.Optional;
import java.util.UUID;

/** Finds a tenant's users. */
public interface UserQuery {

    Optional<UserView> findById(UUID id);

    /** {@code username} must already be normalized to lowercase. */
    Optional<UserView> findByTenantIdAndUsername(UUID tenantId, String username);
}
