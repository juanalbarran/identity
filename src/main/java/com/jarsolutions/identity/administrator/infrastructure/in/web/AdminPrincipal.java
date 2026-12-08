package com.jarsolutions.identity.administrator.infrastructure.in.web;

import java.io.Serializable;
import java.security.Principal;
import java.util.UUID;

import com.jarsolutions.identity.administrator.domain.SignedInAdministrator;

/** The administrator held by the admin console session. */
public record AdminPrincipal(UUID administratorId, UUID tenantId, String tenantName, String username)
        implements Principal, Serializable {

    static AdminPrincipal of(SignedInAdministrator administrator) {
        return new AdminPrincipal(administrator.administratorId(), administrator.tenantId(),
                administrator.tenantName(), administrator.username());
    }

    @Override
    public String getName() {
        return username;
    }
}
