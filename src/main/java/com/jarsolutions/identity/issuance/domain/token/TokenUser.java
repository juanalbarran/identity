package com.jarsolutions.identity.issuance.domain.token;

import java.util.UUID;

/** The user a token is issued for, as far as the token's claims need them. */
public record TokenUser(
        UUID id, UUID tenantId, String username, String email, boolean emailVerified, boolean enabled) {
}
