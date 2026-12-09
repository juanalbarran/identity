package com.jarsolutions.identity.issuance.domain.token;

import java.util.Set;
import java.util.UUID;

/** What tokens issued for a user and an application say about the user. */
public record TokenSubject(
        UUID userId,
        UUID tenantId,
        String username,
        String email,
        boolean emailVerified,
        Set<String> permissions) {

    public TokenSubject {
        permissions = Set.copyOf(permissions);
    }
}
