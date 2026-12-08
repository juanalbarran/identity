package com.jarsolutions.identity.signingkey.application.port.in;

public interface EnsureActiveSigningKeyUseCase {

    /** Creates and stores a new active key if there is none. */
    void ensureActiveKey();
}
