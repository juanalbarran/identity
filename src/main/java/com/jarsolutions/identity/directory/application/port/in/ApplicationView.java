package com.jarsolutions.identity.directory.application.port.in;

import java.util.Set;
import java.util.UUID;

/**
 * An application as the other contexts see it. The client type and protocol are
 * flattened into flags, so the directory's enums stay inside the directory.
 *
 * @param clientSecretHash the hashed secret of a confidential client, {@code null} for a
 *     public client
 */
public record ApplicationView(
        UUID id,
        UUID tenantId,
        String name,
        String clientId,
        String clientSecretHash,
        boolean publicClient,
        boolean oidc,
        boolean ssoEnabled,
        Set<String> redirectUris,
        Set<String> postLogoutRedirectUris) {

    public ApplicationView {
        redirectUris = Set.copyOf(redirectUris);
        postLogoutRedirectUris = Set.copyOf(postLogoutRedirectUris);
    }
}
