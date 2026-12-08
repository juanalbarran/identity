package com.jarsolutions.identity.common.application.port.out;

/** One-way hashing of user and administrator passwords. */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hash);
}
