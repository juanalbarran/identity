package com.jarsolutions.identity.tenant.application.port.out;

import java.util.Optional;
import java.util.UUID;

import com.jarsolutions.identity.tenant.domain.Tenant;

public interface LoadTenantPort {

    Optional<Tenant> findById(UUID id);

    boolean existsByName(String name);
}
