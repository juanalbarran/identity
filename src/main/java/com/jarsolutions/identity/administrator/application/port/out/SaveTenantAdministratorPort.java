package com.jarsolutions.identity.administrator.application.port.out;

import java.util.UUID;

import com.jarsolutions.identity.administrator.domain.AdministratorUsernameTakenException;
import com.jarsolutions.identity.administrator.domain.TenantAdministrator;

public interface SaveTenantAdministratorPort {

    /**
     * Creates an enabled administrator.
     *
     * @throws AdministratorUsernameTakenException if another administrator has the
     *     username, including one created concurrently
     */
    TenantAdministrator create(UUID tenantId, String username, String email, String passwordHash);
}
