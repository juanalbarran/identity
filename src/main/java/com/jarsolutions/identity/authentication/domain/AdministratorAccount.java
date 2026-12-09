package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** A tenant administrator's sign-in credentials and state, with the tenant they manage. */
public record AdministratorAccount(
        UUID id, UUID tenantId, String tenantName, String username, String passwordHash, boolean enabled) {
}
