package com.jarsolutions.identity.application.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationJpaRepository extends JpaRepository<ApplicationEntity, UUID> {

    /** The tenant of an OAuth 2.0 request is derived from its client id. */
    Optional<ApplicationEntity> findByClientId(String clientId);

    Optional<ApplicationEntity> findByTenantIdAndName(UUID tenantId, String name);

    List<ApplicationEntity> findAllByTenantId(UUID tenantId);
}
