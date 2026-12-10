package com.jarsolutions.identity.directory.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.user.User;

public interface LoadUserPort {

    Optional<User> findById(UUID id);

    /** {@code username} must already be normalized to lowercase. */
    Optional<User> findByTenantIdAndUsername(UUID tenantId, String username);

    /** {@code email} must already be normalized to lowercase. */
    Optional<User> findByTenantIdAndEmail(UUID tenantId, String email);

    /**
     * One page of the tenant's users, sorted by username.
     *
     * @param page counted from 0
     */
    List<User> findPageByTenantId(UUID tenantId, int page, int size);

    long countByTenantId(UUID tenantId);
}
