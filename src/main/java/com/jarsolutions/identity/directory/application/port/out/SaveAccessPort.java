package com.jarsolutions.identity.directory.application.port.out;

import java.util.UUID;

public interface SaveAccessPort {

    /**
     * Grants the user access to the application, unless they already have it. The user
     * and the application must both belong to the tenant.
     */
    void grant(UUID tenantId, UUID userId, UUID applicationId);

    /**
     * Revokes the user's access to the application, if they have it. Their roles in the
     * application go with it.
     */
    void revoke(UUID userId, UUID applicationId);
}
