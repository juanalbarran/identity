package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;

/**
 * Reads the authorization request Spring Security saved in the session before sending
 * the browser to the login page. Its {@code client_id} tells which application, and so
 * which tenant, the user is signing in to.
 */
final class SavedAuthorizationRequests {

    private static final RequestCache REQUEST_CACHE = new HttpSessionRequestCache();

    private SavedAuthorizationRequests() {
    }

    static Optional<String> clientId(HttpServletRequest request, HttpServletResponse response) {
        SavedRequest saved = REQUEST_CACHE.getRequest(request, response);
        if (saved == null) {
            return Optional.empty();
        }
        String[] values = saved.getParameterValues("client_id");
        return values == null || values.length != 1 || values[0].isBlank() ? Optional.empty() : Optional.of(values[0]);
    }
}
