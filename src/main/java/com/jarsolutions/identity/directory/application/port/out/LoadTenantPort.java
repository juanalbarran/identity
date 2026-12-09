package com.jarsolutions.identity.directory.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.directory.domain.tenant.Tenant;

public interface LoadTenantPort {

    Optional<Tenant> findById(UUID id);

    boolean existsByName(String name);
}
