package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

import com.jarsolutions.identity.authentication.application.port.in.SignInSessionQuery;

/**
 * Runs before the authorization endpoint. When the browser already holds a user
 * session, it checks the session may sign in to the requested application: same
 * tenant, user still enabled and with access, and Single Sign-On (SSO) allowed between
 * the two applications. Otherwise it discards the session's authentication, so the
 * authorization endpoint sends the browser to the login page.
 */
class UserSessionGuardFilter extends OncePerRequestFilter {

    private final String authorizationEndpoint;
    private final SignInSessionQuery sessions;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy holder = SecurityContextHolder.getContextHolderStrategy();

    UserSessionGuardFilter(String authorizationEndpoint, SignInSessionQuery sessions) {
        this.authorizationEndpoint = authorizationEndpoint;
        this.sessions = sessions;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !authorizationEndpoint.equals(request.getRequestURI().substring(request.getContextPath().length()));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = holder.getContext().getAuthentication();
        String clientId = request.getParameter("client_id");
        if (authentication instanceof UsernamePasswordAuthenticationToken && authentication.isAuthenticated()
                && clientId != null && !mayReuse(authentication, clientId)) {
            holder.clearContext();
            contextRepository.saveContext(holder.createEmptyContext(), request, response);
        }
        chain.doFilter(request, response);
    }

    private boolean mayReuse(Authentication authentication, String clientId) {
        UUID userId;
        try {
            userId = UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException e) {
            return false;
        }
        // UserAuthenticationProvider stores the client id the session signed in for
        Optional<String> signedInFor = authentication.getDetails() instanceof String signedInClientId
                ? Optional.of(signedInClientId)
                : Optional.empty();
        return sessions.canReuseSession(userId, signedInFor, clientId);
    }
}
