package com.jarsolutions.identity.application.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.application.domain.Application;

public interface LoadApplicationPort {

    Optional<Application> findById(UUID id);

    Optional<Application> findByClientId(String clientId);
}
