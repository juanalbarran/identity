package com.jarsolutions.identity.issuance.application.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jarsolutions.identity.issuance.application.port.in.EnsureActiveSigningKeyUseCase;
import com.jarsolutions.identity.issuance.application.port.in.GetSigningKeysQuery;
import com.jarsolutions.identity.issuance.application.port.out.KeyPairGeneratorPort;
import com.jarsolutions.identity.issuance.application.port.out.PrivateKeyCipherPort;
import com.jarsolutions.identity.issuance.application.port.out.SigningKeyPersistencePort;
import com.jarsolutions.identity.issuance.domain.signingkey.KeyMaterial;
import com.jarsolutions.identity.issuance.domain.signingkey.SigningKey;
import com.jarsolutions.identity.issuance.domain.signingkey.SigningKeyStatus;

@Service
class SigningKeyService implements EnsureActiveSigningKeyUseCase, GetSigningKeysQuery {

    private final SigningKeyPersistencePort keys;
    private final KeyPairGeneratorPort generator;
    private final PrivateKeyCipherPort cipher;

    SigningKeyService(SigningKeyPersistencePort keys, KeyPairGeneratorPort generator, PrivateKeyCipherPort cipher) {
        this.keys = keys;
        this.generator = generator;
        this.cipher = cipher;
    }

    @Override
    @Transactional
    public void ensureActiveKey() {
        if (keys.findActive().isPresent()) {
            return;
        }
        KeyMaterial material = generator.generate();
        keys.save(new SigningKey(
                material.kid(),
                material.algorithm(),
                material.publicKey(),
                cipher.encrypt(material.privateKey()),
                SigningKeyStatus.ACTIVE,
                null));
    }

    @Override
    @Transactional(readOnly = true)
    public KeyMaterial activeKey() {
        SigningKey key = keys.findActive()
                .orElseThrow(() -> new IllegalStateException("There is no active signing key"));
        return new KeyMaterial(key.kid(), key.algorithm(), key.publicKey(), cipher.decrypt(key.privateKeyEncrypted()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> publishedPublicKeys() {
        return keys.findPublished().stream().map(SigningKey::publicKey).toList();
    }
}
