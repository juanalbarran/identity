package com.jarsolutions.identity.issuance.domain.signingkey;

public enum SigningKeyStatus {
    /** Signs new tokens. At most one key is active. */
    ACTIVE,
    /** No longer signs, but is still published for verification. */
    RETIRED
}
