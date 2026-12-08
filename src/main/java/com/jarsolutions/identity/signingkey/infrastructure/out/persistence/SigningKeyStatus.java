package com.jarsolutions.identity.signingkey.infrastructure.out.persistence;

/** Values of {@code signing_keys.status}; must match {@code ck_signing_keys_status}. */
public enum SigningKeyStatus {
    /** Signs new tokens. At most one key is active. */
    ACTIVE,
    /** No longer signs tokens; stays published until the tokens it signed expire. */
    RETIRED
}
