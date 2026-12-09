package com.jarsolutions.identity.directory.domain.tenant;

import java.util.UUID;

/** A person who signs in to the admin console to manage one tenant. Usernames are globally unique. */
public record TenantAdministrator(
        UUID id,
        UUID tenantId,
        String username,
        String email,
        String passwordHash,
        boolean enabled) {
}
