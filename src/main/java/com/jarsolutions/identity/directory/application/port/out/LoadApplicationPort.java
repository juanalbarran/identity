package com.jarsolutions.identity.directory.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.application.Application;

public interface LoadApplicationPort {

    Optional<Application> findById(UUID id);

    Optional<Application> findByClientId(String clientId);
}
