package com.jarsolutions.identity.administrator.infrastructure.in.web;

import java.util.List;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.FactorGrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.jarsolutions.identity.administrator.application.port.in.AuthenticateAdministratorUseCase;
import com.jarsolutions.identity.administrator.domain.SignedInAdministrator;

/** Authenticates administrators from the admin login form against {@code tenant_administrators}. */
class AdminAuthenticationProvider implements AuthenticationProvider {

    static final String ADMIN_AUTHORITY = "ROLE_TENANT_ADMIN";

    private final AuthenticateAdministratorUseCase authenticateAdministrator;

    AdminAuthenticationProvider(AuthenticateAdministratorUseCase authenticateAdministrator) {
        this.authenticateAdministrator = authenticateAdministrator;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String password = authentication.getCredentials() == null ? null : authentication.getCredentials().toString();
        return authenticateAdministrator.authenticate(authentication.getName(), password)
                .map(AdminAuthenticationProvider::authenticated)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));
    }

    /** The authentication of a signed-in administrator, as the admin console session holds it. */
    static Authentication authenticated(SignedInAdministrator administrator) {
        return UsernamePasswordAuthenticationToken.authenticated(
                AdminPrincipal.of(administrator), null,
                List.of(new SimpleGrantedAuthority(ADMIN_AUTHORITY),
                        FactorGrantedAuthority.fromAuthority(FactorGrantedAuthority.PASSWORD_AUTHORITY)));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
