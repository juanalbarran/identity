package com.jarsolutions.identity.directory.application.service;

import com.jarsolutions.identity.common.application.port.out.PasswordHasher;

/** A readable stand-in for bcrypt: "hashed:" followed by the password. */
class FakePasswordHasher implements PasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return hash(rawPassword).equals(hash);
    }
}
