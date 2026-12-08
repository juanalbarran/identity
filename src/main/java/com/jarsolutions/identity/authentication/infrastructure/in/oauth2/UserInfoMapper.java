package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import java.util.UUID;
import java.util.function.Function;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcUserInfoAuthenticationContext;

import com.jarsolutions.identity.authentication.application.port.in.TokenSubjectQuery;
import com.jarsolutions.identity.authentication.domain.TokenSubject;

/** The user info response: {@code sub}, {@code preferred_username}, and the email when granted. */
class UserInfoMapper implements Function<OidcUserInfoAuthenticationContext, OidcUserInfo> {

    private final TokenSubjectQuery tokenSubjects;

    UserInfoMapper(TokenSubjectQuery tokenSubjects) {
        this.tokenSubjects = tokenSubjects;
    }

    @Override
    public OidcUserInfo apply(OidcUserInfoAuthenticationContext context) {
        OAuth2Authorization authorization = context.getAuthorization();
        TokenSubject subject = tokenSubjects
                .tokenSubject(UUID.fromString(authorization.getPrincipalName()),
                        UUID.fromString(authorization.getRegisteredClientId()))
                .orElseThrow(() -> new OAuth2AuthenticationException(OAuth2ErrorCodes.INVALID_TOKEN));
        OidcUserInfo.Builder builder = OidcUserInfo.builder()
                .subject(subject.userId().toString())
                .preferredUsername(subject.username());
        if (context.getAccessToken().getScopes().contains(OidcScopes.EMAIL) && subject.email() != null) {
            builder.email(subject.email()).emailVerified(subject.emailVerified());
        }
        return builder.build();
    }
}
