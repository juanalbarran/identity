package com.jarsolutions.identity.access.infrastructure.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Whether a user may access an application is {@code existsById(new UserApplicationAccessId(user, application))}. */
public interface UserApplicationAccessJpaRepository
        extends JpaRepository<UserApplicationAccessEntity, UserApplicationAccessId> {

    List<UserApplicationAccessEntity> findAllByIdUserId(UUID userId);

    List<UserApplicationAccessEntity> findAllByIdApplicationId(UUID applicationId);
}
