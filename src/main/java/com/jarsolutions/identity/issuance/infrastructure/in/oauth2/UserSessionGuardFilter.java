package com.jarsolutions.identity.issuance.infrastructure.in.oauth2;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

import com.jarsolutions.identity.authentication.application.port.in.UserSessionGuard;

/**
 * Runs before the authorization endpoint. When the browser already holds a user
 * session, the sign-in's {@link UserSessionGuard} decides whether it may be reused for
 * the requested application; when it may not, the authorization endpoint finds no
 * sign-in and sends the browser to the login page.
 */
class UserSessionGuardFilter extends OncePerRequestFilter {

    private final String authorizationEndpoint;
    private final UserSessionGuard guard;

    UserSessionGuardFilter(String authorizationEndpoint, UserSessionGuard guard) {
        this.authorizationEndpoint = authorizationEndpoint;
        this.guard = guard;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !authorizationEndpoint.equals(request.getRequestURI().substring(request.getContextPath().length()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        guard.check(request, response);
        chain.doFilter(request, response);
    }
}
