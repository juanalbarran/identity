package com.jarsolutions.identity.administrator.infrastructure.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantAdministratorJpaRepository extends JpaRepository<TenantAdministratorEntity, UUID> {

    /** Usernames are unique across tenants: the admin console has a single sign-in page. */
    Optional<TenantAdministratorEntity> findByUsername(String username);
}
