package com.jarsolutions.identity.directory.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {

    /** Usernames are only unique within a tenant, so the tenant is always part of the lookup. */
    Optional<UserEntity> findByTenantIdAndUsername(UUID tenantId, String username);

    Optional<UserEntity> findByTenantIdAndEmail(UUID tenantId, String email);

    List<UserEntity> findAllByTenantId(UUID tenantId);

    List<UserEntity> findAllByTenantId(UUID tenantId, Pageable pageable);

    long countByTenantId(UUID tenantId);
}
