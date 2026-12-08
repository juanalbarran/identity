package com.jarsolutions.identity.signingkey.infrastructure.in.startup;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import com.jarsolutions.identity.signingkey.application.port.in.EnsureActiveSigningKeyUseCase;

/**
 * Makes sure an active signing key exists before the web server accepts requests: on
 * the first start, a new key is generated and stored.
 */
@Component
class SigningKeyBootstrap implements SmartInitializingSingleton {

    private final EnsureActiveSigningKeyUseCase ensureActiveSigningKey;

    SigningKeyBootstrap(EnsureActiveSigningKeyUseCase ensureActiveSigningKey) {
        this.ensureActiveSigningKey = ensureActiveSigningKey;
    }

    @Override
    public void afterSingletonsInstantiated() {
        ensureActiveSigningKey.ensureActiveKey();
    }
}
