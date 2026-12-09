package com.jarsolutions.identity.authentication.infrastructure.in.web;

import java.util.Optional;
import java.util.UUID;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import com.jarsolutions.identity.authentication.application.port.in.SignInSessionQuery;
import com.jarsolutions.identity.authentication.application.port.in.UserSessionGuard;

/**
 * Reads the user sign-in that {@link UserAuthenticationProvider} stored in the session
 * and discards it when {@link SignInSessionQuery} refuses to reuse it.
 */
@Component
class SessionReuseGuard implements UserSessionGuard {

    private final SignInSessionQuery sessions;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy holder = SecurityContextHolder.getContextHolderStrategy();

    SessionReuseGuard(SignInSessionQuery sessions) {
        this.sessions = sessions;
    }

    @Override
    public void check(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = holder.getContext().getAuthentication();
        String clientId = request.getParameter("client_id");
        if (authentication instanceof UsernamePasswordAuthenticationToken && authentication.isAuthenticated()
                && clientId != null && !mayReuse(authentication, clientId)) {
            holder.clearContext();
            contextRepository.saveContext(holder.createEmptyContext(), request, response);
        }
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
