package com.jarsolutions.identity.access.infrastructure.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleJpaRepository extends JpaRepository<UserRoleEntity, UserRoleId> {

    List<UserRoleEntity> findAllByIdUserIdAndApplicationId(UUID userId, UUID applicationId);
}
