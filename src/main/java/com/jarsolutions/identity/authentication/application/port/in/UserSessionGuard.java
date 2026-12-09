package com.jarsolutions.identity.authentication.application.port.in;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Decides whether the browser's user session may be reused for an authorization
 * request: same tenant, user still enabled and with access, and Single Sign-On (SSO)
 * allowed between the two applications. The session lives in the request, so this
 * port takes the request and response.
 */
public interface UserSessionGuard {

    /**
     * Discards the session's user sign-in when it may not be reused for the
     * application the request names in {@code client_id}, so that the user signs in
     * again. Leaves the session alone otherwise.
     */
    void check(HttpServletRequest request, HttpServletResponse response);
}
