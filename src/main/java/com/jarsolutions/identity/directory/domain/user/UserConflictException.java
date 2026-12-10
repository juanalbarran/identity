package com.jarsolutions.identity.directory.domain.user;

/** A user whose username, email, or both are already taken within the tenant. */
public class UserConflictException extends RuntimeException {

    private final boolean usernameTaken;
    private final boolean emailTaken;

    public UserConflictException(boolean usernameTaken, boolean emailTaken) {
        super("User conflict: username taken=" + usernameTaken + ", email taken=" + emailTaken);
        this.usernameTaken = usernameTaken;
        this.emailTaken = emailTaken;
    }

    public boolean usernameTaken() {
        return usernameTaken;
    }

    public boolean emailTaken() {
        return emailTaken;
    }
}
