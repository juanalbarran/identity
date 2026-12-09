package com.jarsolutions.identity.authentication.infrastructure.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import com.jarsolutions.identity.authentication.application.port.in.AdminPrincipal;
import com.jarsolutions.identity.authentication.application.port.in.SignInAdministratorUseCase;

/**
 * Where the admin console keeps its sign-in: a session attribute of its own, separate
 * from the user sign-in's.
 */
@Component
class AdminSessions implements SignInAdministratorUseCase {

    static final String SECURITY_CONTEXT_ATTRIBUTE = "IDENTITY_ADMIN_SECURITY_CONTEXT";

    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy holder = SecurityContextHolder.getContextHolderStrategy();

    AdminSessions() {
        contexts.setSpringSecurityContextKey(SECURITY_CONTEXT_ATTRIBUTE);
    }

    SecurityContextRepository contextRepository() {
        return contexts;
    }

    /**
     * Signs an administrator in, as a successful form login would: a new session id
     * against session fixation, then the authentication stored in the admin attribute.
     */
    @Override
    public void signIn(AdminPrincipal administrator, HttpServletRequest request, HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        Authentication authentication = AdminAuthenticationProvider.authenticated(administrator);
        SecurityContext context = holder.createEmptyContext();
        context.setAuthentication(authentication);
        holder.setContext(context);
        contexts.saveContext(context, request, response);
    }
}
