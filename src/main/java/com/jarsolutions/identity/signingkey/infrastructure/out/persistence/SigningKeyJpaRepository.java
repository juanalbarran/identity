package com.jarsolutions.identity.signingkey.infrastructure.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SigningKeyJpaRepository extends JpaRepository<SigningKeyEntity, UUID> {

    /** The key that signs new tokens; the database allows at most one. */
    @Query("select k from SigningKeyEntity k where k.status = com.jarsolutions.identity.signingkey.infrastructure.out.persistence.SigningKeyStatus.ACTIVE")
    Optional<SigningKeyEntity> findActive();

    List<SigningKeyEntity> findAllByStatusIn(Collection<SigningKeyStatus> statuses);
}
