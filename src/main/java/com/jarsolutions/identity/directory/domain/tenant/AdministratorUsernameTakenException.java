package com.jarsolutions.identity.directory.domain.tenant;

/** Another administrator, of any tenant, already has this username. */
public class AdministratorUsernameTakenException extends RuntimeException {

    public AdministratorUsernameTakenException(String username) {
        super("The administrator username is already taken: " + username);
    }
}
