package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import java.util.List;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.jarsolutions.identity.authentication.application.port.in.AuthenticateUserUseCase;
import com.jarsolutions.identity.authentication.domain.AuthenticationResult;

/**
 * Authenticates a tenant's user from the login form, in the tenant of the application
 * named by the saved authorization request.
 *
 * <p>The result's principal is the user's id as a string, so it becomes the
 * {@code principal_name} of the authorization and the {@code sub} of the tokens. Its
 * details are the client id the user signed in for, also a string. The authorization
 * service stores the result as JSON, and only Spring Security's own types and plain
 * values are allowed there.
 */
class UserAuthenticationProvider implements AuthenticationProvider {

    static final String USER_AUTHORITY = "ROLE_USER";

    private final AuthenticateUserUseCase authenticateUser;

    UserAuthenticationProvider(AuthenticateUserUseCase authenticateUser) {
        this.authenticateUser = authenticateUser;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String clientId = authentication.getDetails() instanceof SignInDetails details ? details.clientId() : null;
        String password = authentication.getCredentials() == null ? null : authentication.getCredentials().toString();
        AuthenticationResult result = authenticateUser.authenticate(clientId, authentication.getName(), password);
        return switch (result) {
            case AuthenticationResult.Authenticated authenticated -> {
                UsernamePasswordAuthenticationToken signedIn = UsernamePasswordAuthenticationToken.authenticated(
                        authenticated.user().userId().toString(), null,
                        // The password factor carries the sign-in time, the ID token's auth_time
                        List.of(new SimpleGrantedAuthority(USER_AUTHORITY),
                                FactorGrantedAuthority.fromAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY)));
                signedIn.setDetails(clientId);
                yield signedIn;
            }
            case AuthenticationResult.Rejected rejected -> throw new SignInRejectedException(rejected.reason());
        };
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
