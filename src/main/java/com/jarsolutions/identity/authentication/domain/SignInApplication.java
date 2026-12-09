package com.jarsolutions.identity.authentication.domain;

import java.util.UUID;

/** The application a user signs in to, as far as sign-in and session reuse need it. */
public record SignInApplication(UUID id, UUID tenantId, String name, boolean ssoEnabled) {
}
