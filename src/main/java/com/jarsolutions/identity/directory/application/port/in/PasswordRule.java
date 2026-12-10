package com.jarsolutions.identity.directory.application.port.in;

import java.nio.charset.StandardCharsets;

/** How long a password chosen for an administrator or a user may be. */
public final class PasswordRule {

    public static final int MIN_BYTES = 12;
    /** bcrypt ignores everything past 72 bytes, so longer passwords are refused. */
    public static final int MAX_BYTES = 72;

    public static final String MESSAGE = "Use 12 to 72 bytes; most characters are one byte.";

    private PasswordRule() {
    }

    public static boolean hasValidLength(String password) {
        if (password == null) {
            return false;
        }
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        return bytes >= MIN_BYTES && bytes <= MAX_BYTES;
    }
}
