package com.jarsolutions.identity.directory.domain.tenant;

/** A registration whose tenant name, username, or both are already taken. */
public class RegistrationConflictException extends RuntimeException {

    private final boolean tenantNameTaken;
    private final boolean usernameTaken;

    public RegistrationConflictException(boolean tenantNameTaken, boolean usernameTaken) {
        super("Registration conflict: tenant name taken=" + tenantNameTaken + ", username taken=" + usernameTaken);
        this.tenantNameTaken = tenantNameTaken;
        this.usernameTaken = usernameTaken;
    }

    public boolean tenantNameTaken() {
        return tenantNameTaken;
    }

    public boolean usernameTaken() {
        return usernameTaken;
    }
}
