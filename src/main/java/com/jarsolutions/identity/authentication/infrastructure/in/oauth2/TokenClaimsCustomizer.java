package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

import com.jarsolutions.identity.authentication.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.authentication.domain.TokenSubject;

/**
 * Adds {@code tenant_id} and {@code preferred_username} to access and ID tokens, and
 * the user's {@code permissions} in the requesting application to access tokens. A user
 * who was disabled or lost access since signing in gets no new tokens.
 */
class TokenClaimsCustomizer implements OAuth2TokenCustomizer<JwtEncodingContext> {

    private final TokenSubjectQuery tokenSubjects;
    private final SigningKeyJwkSource keys;
    private final Duration idTokenTimeToLive;

    TokenClaimsCustomizer(TokenSubjectQuery tokenSubjects, SigningKeyJwkSource keys, Duration idTokenTimeToLive) {
        this.tokenSubjects = tokenSubjects;
        this.keys = keys;
        this.idTokenTimeToLive = idTokenTimeToLive;
    }

    @Override
    public void customize(JwtEncodingContext context) {
        context.getJwsHeader().keyId(keys.activeKid());

        UUID userId = parse(context.getPrincipal().getName());
        UUID applicationId = parse(context.getRegisteredClient().getId());
        if (userId == null || applicationId == null) {
            return;
        }
        TokenSubject subject = tokenSubjects.tokenSubject(userId, applicationId)
                .orElseThrow(() -> new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_GRANT));

        context.getClaims()
                .claim("tenant_id", subject.tenantId().toString())
                .claim("preferred_username", subject.username());
        if (OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
            // A mutable list: the claims are also stored as JSON in the authorization,
            // where only common collection types are allowed
            List<String> permissions = new ArrayList<>(subject.permissions());
            Collections.sort(permissions);
            context.getClaims().claim("permissions", permissions);
        } else if (OidcParameterNames.ID_TOKEN.equals(context.getTokenType().getValue())) {
            Instant issuedAt = Instant.now();
            context.getClaims().issuedAt(issuedAt).expiresAt(issuedAt.plus(idTokenTimeToLive));
        }
    }

    private static UUID parse(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
