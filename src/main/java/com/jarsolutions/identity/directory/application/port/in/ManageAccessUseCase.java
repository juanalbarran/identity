package com.jarsolutions.identity.directory.application.port.in;

import java.util.UUID;

/**
 * Grants and revokes users' access to applications. Both methods throw
 * {@link NotFoundInTenantException} if the user or the application does not belong to
 * the tenant.
 */
public interface ManageAccessUseCase {

    /** Grants the user access to the application; nothing changes if they have it. */
    void grant(UUID tenantId, UUID userId, UUID applicationId);

    /**
     * Revokes the user's access to the application, with their roles in it; nothing
     * changes if they do not have it.
     */
    void revoke(UUID tenantId, UUID userId, UUID applicationId);
}
