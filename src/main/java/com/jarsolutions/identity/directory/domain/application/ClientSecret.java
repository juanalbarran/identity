package com.jarsolutions.identity.directory.domain.application;

import java.security.SecureRandom;
import java.util.Base64;

/** Generates the secrets of confidential clients. */
public final class ClientSecret {

    /** 256 bits, as many as the strongest key the secret could stand in for. */
    private static final int BYTES = 32;

    private static final SecureRandom RANDOM = new SecureRandom();

    private ClientSecret() {
    }

    /** A new random secret, URL-safe Base64 without padding (43 characters). */
    public static String generate() {
        byte[] bytes = new byte[BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
