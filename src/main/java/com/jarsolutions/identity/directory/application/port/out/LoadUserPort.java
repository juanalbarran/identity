package com.jarsolutions.identity.directory.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.user.User;

public interface LoadUserPort {

    Optional<User> findById(UUID id);

    /** {@code username} must already be normalized to lowercase. */
    Optional<User> findByTenantIdAndUsername(UUID tenantId, String username);
}
