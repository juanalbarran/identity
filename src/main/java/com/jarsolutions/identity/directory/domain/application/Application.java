package com.jarsolutions.identity.directory.domain.application;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A client registered by a tenant. Its id doubles as the registered client id of the
 * authorization server, and its client id is what the client sends in OAuth 2.0
 * (Open Authorization) requests.
 *
 * <p>A confidential client has a secret and a public client has none. The secret is
 * only ever held as a hash.
 *
 * @param id {@code null} until the application is stored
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

    /**
     * A new application, not stored yet.
     *
     * @param clientSecretHash required for a confidential client, {@code null} for a
     *     public one
     */
    public static Application register(
            UUID tenantId, String clientId, ApplicationSettings settings, String clientSecretHash) {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(clientId, "clientId");
        requireSecretMatchesType(settings.clientType(), clientSecretHash);
        return new Application(null, tenantId, settings.name(), clientId, clientSecretHash,
                settings.clientType(), settings.protocol(), settings.ssoEnabled(),
                settings.redirectUris(), settings.postLogoutRedirectUris());
    }

    /**
     * Whether changing to these settings turns the application into a confidential
     * client that has no secret yet, so a secret must be generated.
     */
    public boolean needsNewSecretFor(ApplicationSettings settings) {
        return settings.clientType() == ClientType.CONFIDENTIAL && clientSecretHash == null;
    }

    /**
     * The application with new settings. A confidential client keeps its secret, a
     * public client drops it.
     *
     * @param newSecretHash the hash of a new secret, required exactly when
     *     {@link #needsNewSecretFor} is {@code true}, otherwise {@code null}
     */
    public Application reconfigure(ApplicationSettings settings, String newSecretHash) {
        if (needsNewSecretFor(settings) != (newSecretHash != null)) {
            throw new IllegalArgumentException("A new secret is needed exactly when a client becomes confidential");
        }
        String secretHash = settings.clientType() == ClientType.PUBLIC ? null
                : newSecretHash != null ? newSecretHash : clientSecretHash;
        return new Application(id, tenantId, settings.name(), clientId, secretHash,
                settings.clientType(), settings.protocol(), settings.ssoEnabled(),
                settings.redirectUris(), settings.postLogoutRedirectUris());
    }

    /** The application with a new secret, which replaces the old one at once. */
    public Application withNewSecret(String newSecretHash) {
        if (clientType != ClientType.CONFIDENTIAL) {
            throw new InvalidApplicationException("Only a confidential client has a secret.");
        }
        Objects.requireNonNull(newSecretHash, "newSecretHash");
        return new Application(id, tenantId, name, clientId, newSecretHash, clientType, protocol, ssoEnabled,
                redirectUris, postLogoutRedirectUris);
    }

    public boolean isOidc() {
        return protocol == Protocol.OIDC;
    }

    public boolean isPublicClient() {
        return clientType == ClientType.PUBLIC;
    }

    private static void requireSecretMatchesType(ClientType clientType, String clientSecretHash) {
        if ((clientType == ClientType.CONFIDENTIAL) != (clientSecretHash != null)) {
            throw new IllegalArgumentException("A confidential client needs a secret and a public client has none");
        }
    }
}
