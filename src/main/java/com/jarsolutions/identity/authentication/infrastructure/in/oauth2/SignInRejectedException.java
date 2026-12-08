package com.jarsolutions.identity.authentication.infrastructure.in.oauth2;

import org.springframework.security.core.AuthenticationException;

import com.jarsolutions.identity.authentication.domain.SignInRejection;

/** A refused sign-in; the login page turns its reason into a message. */
public class SignInRejectedException extends AuthenticationException {

    private final SignInRejection reason;

    SignInRejectedException(SignInRejection reason) {
        super("Sign-in rejected: " + reason);
        this.reason = reason;
    }

    public SignInRejection reason() {
        return reason;
    }
}
