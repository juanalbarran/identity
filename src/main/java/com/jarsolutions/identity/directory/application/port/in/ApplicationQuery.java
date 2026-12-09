package com.jarsolutions.identity.directory.application.port.in;

import java.util.Optional;
import java.util.UUID;

/** Finds a tenant's applications, for sign-in and for the authorization server. */
public interface ApplicationQuery {

    Optional<ApplicationView> findById(UUID id);

    Optional<ApplicationView> findByClientId(String clientId);
}
