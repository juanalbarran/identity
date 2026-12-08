package com.jarsolutions.identity.administrator.domain;

/** Another administrator, of any tenant, already has this username. */
public class AdministratorUsernameTakenException extends RuntimeException {

    public AdministratorUsernameTakenException(String username) {
        super("The administrator username is already taken: " + username);
    }
}
