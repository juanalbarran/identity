package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** A user whose credentials were verified for a given application. */
public record AuthenticatedUser(UUID userId, UUID tenantId, String username) {
}
