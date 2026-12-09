package com.jarsolutions.identity.authentication.application.port.in;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Signs an administrator in to the admin console without asking for their password,
 * for an administrator whose identity the caller has just established, such as one
 * who has just registered. The sign-in lives in the browser session, so this port
 * takes the request and response.
 */
public interface SignInAdministratorUseCase {

    /**
     * Signs the administrator in as a successful form login would: a new session id
     * against session fixation, then the sign-in stored in the admin console session.
     */
    void signIn(AdminPrincipal administrator, HttpServletRequest request, HttpServletResponse response);
}
