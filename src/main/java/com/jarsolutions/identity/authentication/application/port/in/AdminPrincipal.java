package com.jarsolutions.identity.authentication.application.port.in;

import java.io.Serializable;
import java.security.Principal;
import java.util.UUID;

/**
 * The administrator held by the admin console session. Admin console pages of other
 * contexts read it as the signed-in administrator.
 */
public record AdminPrincipal(UUID administratorId, UUID tenantId, String tenantName, String username)
        implements Principal, Serializable {

    @Override
    public String getName() {
        return username;
    }
}
