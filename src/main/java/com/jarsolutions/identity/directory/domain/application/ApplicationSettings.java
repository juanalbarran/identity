package com.jarsolutions.identity.directory.domain.application;

import java.util.Objects;
import java.util.Set;

/**
 * What a tenant administrator configures for an application: everything but its client
 * id, which never changes, and its secret, which the server generates.
 *
 * @throws InvalidApplicationException if Single Sign-On (SSO) is enabled without OpenID
 *     Connect (OIDC), there is no redirect URI, or a redirect URI breaks
 *     {@link RedirectUriRule}
 */
public record ApplicationSettings(
        String name,
        ClientType clientType,
        Protocol protocol,
        boolean ssoEnabled,
        Set<String> redirectUris,
        Set<String> postLogoutRedirectUris) {

    public ApplicationSettings {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(clientType, "clientType");
        Objects.requireNonNull(protocol, "protocol");
        redirectUris = Set.copyOf(redirectUris);
        postLogoutRedirectUris = Set.copyOf(postLogoutRedirectUris);
        if (ssoEnabled && !allowsSso(protocol)) {
            throw new InvalidApplicationException("Single Sign-On (SSO) requires OpenID Connect (OIDC).");
        }
        if (redirectUris.isEmpty()) {
            throw new InvalidApplicationException("An application needs at least one redirect URI.");
        }
        for (String uri : redirectUris) {
            RedirectUriRule.problem(uri).ifPresent(problem -> {
                throw new InvalidApplicationException(problem);
            });
        }
        for (String uri : postLogoutRedirectUris) {
            RedirectUriRule.problem(uri).ifPresent(problem -> {
                throw new InvalidApplicationException(problem);
            });
        }
    }

    /**
     * Single Sign-On (SSO) needs OpenID Connect (OIDC): OAuth 2.0 (Open Authorization)
     * alone does not tell the application who the user is.
     */
    public static boolean allowsSso(Protocol protocol) {
        return protocol == Protocol.OIDC;
    }
}
