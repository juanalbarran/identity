package com.jarsolutions.identity.application.infrastructure.out.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Whether a call is allowed is {@code existsById(new ApplicationCallId(caller, target))}. */
public interface ApplicationCallJpaRepository extends JpaRepository<ApplicationCallEntity, ApplicationCallId> {

    List<ApplicationCallEntity> findAllByIdCallerApplicationId(UUID callerApplicationId);
}
