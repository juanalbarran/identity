package com.jarsolutions.identity.directory.domain.user;

import java.util.UUID;

/** A person who signs in to a tenant's applications. Usernames are unique within the tenant. */
public record User(
        UUID id,
        UUID tenantId,
        String username,
        String email,
        boolean emailVerified,
        String passwordHash,
        boolean enabled) {
}
