package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

/**
 * A tenant administrator as the other contexts see it, with the name of the tenant
 * they manage and the password hash that sign-in checks.
 */
public record AdministratorView(
        UUID id,
        UUID tenantId,
        String tenantName,
        String username,
        String passwordHash,
        boolean enabled) {
}
