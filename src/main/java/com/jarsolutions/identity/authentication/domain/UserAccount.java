package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** A user's sign-in credentials and state. */
public record UserAccount(UUID id, UUID tenantId, String username, String passwordHash, boolean enabled) {
}
