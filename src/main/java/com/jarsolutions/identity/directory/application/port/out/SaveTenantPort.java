package com.jarsolutions.identity.directory.application.port.out;

import com.jarsolutions.identity.directory.domain.tenant.Tenant;
import com.jarsolutions.identity.directory.domain.tenant.TenantNameTakenException;

public interface SaveTenantPort {

    /**
     * Creates a tenant.
     *
     * @throws TenantNameTakenException if another tenant has the name, including one
     *     created concurrently
     */
    Tenant create(String name);
}
