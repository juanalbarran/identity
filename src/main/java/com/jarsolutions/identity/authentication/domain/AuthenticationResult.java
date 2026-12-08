package com.jarsolutions.identity.authentication.domain;

/** The outcome of a sign-in attempt. */
public sealed interface AuthenticationResult {

    record Authenticated(AuthenticatedUser user) implements AuthenticationResult {
    }

    record Rejected(SignInRejection reason) implements AuthenticationResult {
    }
}
