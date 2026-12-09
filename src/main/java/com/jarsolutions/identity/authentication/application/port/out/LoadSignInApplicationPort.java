package com.jarsolutions.identity.authentication.application.port.out;

import java.util.Optional;

import com.jarsolutions.identity.authentication.domain.SignInApplication;

/** Finds the application an authorization request comes from. */
public interface LoadSignInApplicationPort {

    Optional<SignInApplication> findByClientId(String clientId);
}
