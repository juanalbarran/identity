package com.jarsolutions.identity.issuance.infrastructure.out.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.jarsolutions.identity.issuance.domain.signingkey.SigningKeyStatus;

interface SigningKeyJpaRepository extends JpaRepository<SigningKeyEntity, UUID> {

    /** The key that signs new tokens; the database allows at most one. */
    @Query("select k from SigningKeyEntity k where k.status = com.jarsolutions.identity.issuance.domain.signingkey.SigningKeyStatus.ACTIVE")
    Optional<SigningKeyEntity> findActive();

    List<SigningKeyEntity> findAllByStatusIn(Collection<SigningKeyStatus> statuses);
}
