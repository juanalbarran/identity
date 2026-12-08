package com.jarsolutions.identity.access.infrastructure.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleJpaRepository extends JpaRepository<RoleEntity, UUID> {

    List<RoleEntity> findAllByApplicationId(UUID applicationId);

    Optional<RoleEntity> findByApplicationIdAndName(UUID applicationId, String name);
}
