package com.jarsolutions.identity.directory.domain.user;

import java.util.UUID;

import com.jarsolutions.identity.directory.domain.access.AccessDecision;

/** A person who signs in to a tenant's applications. Usernames are unique within the tenant. */
public record User(
        UUID id,
        UUID tenantId,
        String username,
        String email,
        boolean emailVerified,
        String passwordHash,
        boolean enabled) {

    /**
     * Whether the user may use an application they have, or have not, been granted
     * access to. Being disabled wins over any grant.
     */
    public AccessDecision accessTo(boolean granted) {
        if (!enabled) {
            return AccessDecision.USER_DISABLED;
        }
        return granted ? AccessDecision.ALLOWED : AccessDecision.NOT_GRANTED;
    }
}
