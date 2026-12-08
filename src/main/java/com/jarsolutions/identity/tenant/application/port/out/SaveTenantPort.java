package com.jarsolutions.identity.tenant.application.port.out;

import com.jarsolutions.identity.tenant.domain.Tenant;
import com.jarsolutions.identity.tenant.domain.TenantNameTakenException;

public interface SaveTenantPort {

    /**
     * Creates a tenant.
     *
     * @throws TenantNameTakenException if another tenant has the name, including one
     *     created concurrently
     */
    Tenant create(String name);
}
