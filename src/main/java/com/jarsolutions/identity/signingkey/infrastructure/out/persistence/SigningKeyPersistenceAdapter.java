package com.jarsolutions.identity.signingkey.infrastructure.out.persistence;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.jarsolutions.identity.signingkey.application.port.out.SigningKeyPersistencePort;
import com.jarsolutions.identity.signingkey.domain.SigningKey;

@Component
class SigningKeyPersistenceAdapter implements SigningKeyPersistencePort {

    private final SigningKeyJpaRepository keys;

    SigningKeyPersistenceAdapter(SigningKeyJpaRepository keys) {
        this.keys = keys;
    }

    @Override
    public Optional<SigningKey> findActive() {
        return keys.findActive().map(SigningKeyPersistenceAdapter::toDomain);
    }

    @Override
    public List<SigningKey> findPublished() {
        return keys.findAllByStatusIn(EnumSet.of(SigningKeyStatus.ACTIVE, SigningKeyStatus.RETIRED)).stream()
                .map(SigningKeyPersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    public void save(SigningKey key) {
        keys.save(new SigningKeyEntity(key.kid(), key.algorithm(), key.publicKey(), key.privateKeyEncrypted()));
    }

    private static SigningKey toDomain(SigningKeyEntity entity) {
        return new SigningKey(
                entity.getKid(),
                entity.getAlgorithm(),
                entity.getPublicKey(),
                entity.getPrivateKeyEncrypted(),
                com.jarsolutions.identity.signingkey.domain.SigningKeyStatus.valueOf(entity.getStatus().name()),
                entity.getCreatedAt());
    }
}
