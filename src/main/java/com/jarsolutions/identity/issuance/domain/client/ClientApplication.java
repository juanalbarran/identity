package com.jarsolutions.identity.issuance.domain.client;

import java.util.Set;
import java.util.UUID;

/**
 * An application as a client of the authorization server: how it authenticates,
 * where tokens may be sent, and whether it gets an ID token.
 *
 * @param clientSecretHash the hashed secret of a confidential client, {@code null} for a
 *     public client
 */
public record ClientApplication(
        UUID id,
        String clientId,
        String name,
        String clientSecretHash,
        boolean publicClient,
        boolean oidc,
        Set<String> redirectUris,
        Set<String> postLogoutRedirectUris) {

    public ClientApplication {
        redirectUris = Set.copyOf(redirectUris);
        postLogoutRedirectUris = Set.copyOf(postLogoutRedirectUris);
    }
}
