package com.jarsolutions.identity.issuance.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.issuance.domain.client.ClientApplication;

/** Finds the applications that are clients of the authorization server. */
public interface LoadClientApplicationPort {

    Optional<ClientApplication> findById(UUID id);

    Optional<ClientApplication> findByClientId(String clientId);
}
