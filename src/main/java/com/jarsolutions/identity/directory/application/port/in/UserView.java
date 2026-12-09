package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

/** A user as the other contexts see it, including the password hash that sign-in checks. */
public record UserView(
        UUID id,
        UUID tenantId,
        String username,
        String email,
        boolean emailVerified,
        String passwordHash,
        boolean enabled) {
}
