package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

/**
 * An application or user that does not exist, or belongs to another tenant. The two
 * cases are not told apart, so an administrator learns nothing about other tenants.
 */
public class NotFoundInTenantException extends RuntimeException {

    public NotFoundInTenantException(String kind, UUID id) {
        super("No " + kind + " " + id + " in the tenant");
    }
}
