package com.jarsolutions.identity.issuance.infrastructure.in.oauth2;

import java.util.UUID;

import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;

import com.jarsolutions.identity.common.infrastructure.config.IdentityProperties;
import com.jarsolutions.identity.issuance.application.port.out.LoadClientApplicationPort;
import com.jarsolutions.identity.issuance.domain.client.ClientApplication;

/**
 * Builds the authorization server's clients from {@code applications}. Read-only:
 * applications are managed by the admin console, not by the authorization server.
 */
class ApplicationRegisteredClientRepository implements RegisteredClientRepository {

    private final LoadClientApplicationPort applications;
    private final IdentityProperties.Tokens tokens;

    ApplicationRegisteredClientRepository(LoadClientApplicationPort applications, IdentityProperties properties) {
        this.applications = applications;
        this.tokens = properties.tokens();
    }

    @Override
    public void save(RegisteredClient registeredClient) {
        throw new UnsupportedOperationException("Applications are managed by the admin console");
    }

    @Override
    public RegisteredClient findById(String id) {
        UUID applicationId;
        try {
            applicationId = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return null;
        }
        return applications.findById(applicationId).map(this::toRegisteredClient).orElse(null);
    }

    @Override
    public RegisteredClient findByClientId(String clientId) {
        return applications.findByClientId(clientId).map(this::toRegisteredClient).orElse(null);
    }

    private RegisteredClient toRegisteredClient(ClientApplication application) {
        RegisteredClient.Builder builder = RegisteredClient.withId(application.id().toString())
                .clientId(application.clientId())
                .clientName(application.name())
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUris(uris -> uris.addAll(application.redirectUris()))
                .postLogoutRedirectUris(uris -> uris.addAll(application.postLogoutRedirectUris()))
                .clientSettings(ClientSettings.builder()
                        .requireProofKey(application.publicClient())
                        .requireAuthorizationConsent(false)
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .authorizationCodeTimeToLive(tokens.authorizationCode())
                        .accessTokenTimeToLive(tokens.accessToken())
                        .refreshTokenTimeToLive(tokens.refreshToken())
                        .reuseRefreshTokens(false)
                        .build());
        if (application.publicClient()) {
            builder.clientAuthenticationMethod(ClientAuthenticationMethod.NONE);
        } else {
            builder.clientSecret(application.clientSecretHash())
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST);
        }
        if (application.oidc()) {
            builder.scope(OidcScopes.OPENID).scope(OidcScopes.PROFILE).scope(OidcScopes.EMAIL);
        }
        return builder.build();
    }
}
