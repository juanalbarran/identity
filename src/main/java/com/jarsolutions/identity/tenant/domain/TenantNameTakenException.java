package com.jarsolutions.identity.tenant.domain;

/** Another tenant already has this name. */
public class TenantNameTakenException extends RuntimeException {

    public TenantNameTakenException(String name) {
        super("The tenant name is already taken: " + name);
    }
}
