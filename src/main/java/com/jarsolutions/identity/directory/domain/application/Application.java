package com.jarsolutions.identity.directory.domain.application;

import java.util.Set;
import java.util.UUID;

/**
 * A client registered by a tenant. Its id doubles as the registered client id of the
 * authorization server, and its client id is what the client sends in OAuth 2.0
 * (Open Authorization) requests.
 *
 * @param clientSecretHash the hashed secret of a confidential client, {@code null} for a
 *     public client
 */
public record Application(
        UUID id,
        UUID tenantId,
        String name,
        String clientId,
        String clientSecretHash,
        ClientType clientType,
        Protocol protocol,
        boolean ssoEnabled,
        Set<String> redirectUris,
        Set<String> postLogoutRedirectUris) {

    public Application {
        redirectUris = Set.copyOf(redirectUris);
        postLogoutRedirectUris = Set.copyOf(postLogoutRedirectUris);
    }

    public boolean isOidc() {
        return protocol == Protocol.OIDC;
    }

    public boolean isPublicClient() {
        return clientType == ClientType.PUBLIC;
    }
}
