package com.jarsolutions.identity.user.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.user.domain.User;

public interface LoadUserPort {

    Optional<User> findById(UUID id);

    /** {@code username} must already be normalized to lowercase. */
    Optional<User> findByTenantIdAndUsername(UUID tenantId, String username);
}
