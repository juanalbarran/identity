package com.jarsolutions.identity.issuance.application.port.in;

public interface EnsureActiveSigningKeyUseCase {

    /** Creates and stores a new active key if there is none. */
    void ensureActiveKey();
}
