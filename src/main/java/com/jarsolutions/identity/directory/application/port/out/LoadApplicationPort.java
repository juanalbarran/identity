package com.jarsolutions.identity.directory.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.application.Application;

public interface LoadApplicationPort {

    Optional<Application> findById(UUID id);

    Optional<Application> findByClientId(String clientId);

    Optional<Application> findByTenantIdAndName(UUID tenantId, String name);

    /** The tenant's applications, sorted by name. */
    List<Application> findAllByTenantId(UUID tenantId);

    long countByTenantId(UUID tenantId);
}
